"""Ensaio local com duas instâncias descartáveis e uma faixa sintética."""
import argparse
import hashlib
import math
import shutil
import struct
import subprocess
import tempfile
import time
import wave
from contextlib import contextmanager
from pathlib import Path

V1 = (Path(__file__).resolve().parents[2] /
      "api-java-backend/src/main/resources/db/migration/V1__create_tables.sql")
IMAGEM = "docker.io/library/mysql:8.4"
ARQUIVOS = ("banco.sql", "faixa.wav")
DADOS = b"""
INSERT INTO users(name,email,password_hash,role_id)
SELECT 'Ensaio','ensaio@example.invalid','invalido',id FROM roles WHERE name='USER';
INSERT INTO artists(name) VALUES ('Artista');
INSERT INTO albums(title,artist_id) VALUES ('Album',1);
INSERT INTO tracks(title,album_id,artist_id,duration_seconds,file_path)
VALUES ('Tom',1,1,1,'faixa.wav');
INSERT INTO playlists(user_id,name) VALUES (1,'Lista');
INSERT INTO playlist_tracks(playlist_id,track_id,position) VALUES (1,1,1);
"""
CONSULTA = b"""
SELECT u.name, r.name, p.name, a.name, b.title, t.title, t.duration_seconds, t.file_path
FROM users u JOIN roles r ON u.role_id=r.id
JOIN playlists p ON p.user_id=u.id JOIN playlist_tracks pt ON pt.playlist_id=p.id
JOIN tracks t ON pt.track_id=t.id JOIN artists a ON t.artist_id=a.id
JOIN albums b ON t.album_id=b.id AND b.artist_id=a.id
WHERE u.email='ensaio@example.invalid' AND pt.position=1;
"""
ESPERADO = b"Ensaio\tUSER\tLista\tArtista\tAlbum\tTom\t1\tfaixa.wav"


def gerar_audio(caminho):
    with wave.open(str(caminho), "wb") as faixa:
        faixa.setparams((1, 2, 8000, 0, "NONE", ""))
        faixa.writeframes(b"".join(struct.pack("<h", int(6000 * math.sin(2 * math.pi * 440 * i / 8000)))
                                   for i in range(8000)))


def conferir_audio(caminho):
    with wave.open(str(caminho), "rb") as faixa:
        if (faixa.getnchannels(), faixa.getsampwidth(), faixa.getframerate(),
                faixa.getnframes()) != (1, 2, 8000, 8000):
            raise ValueError("Formato inesperado")
        dados = faixa.readframes(8000)
        if len(dados) != 16000 or not any(dados):
            raise ValueError("Faixa incompleta ou vazia")


def resumo(pasta):
    return {nome: hashlib.sha256((pasta / nome).read_bytes()).digest() for nome in ARQUIVOS}


def recuperar(copia, destino, original):
    if resumo(copia) != original or not (copia / "banco.sql").stat().st_size:
        raise ValueError("Cópia danificada ou vazia")
    # O resumo pode ter sido gerado depois que o áudio foi cortado.
    conferir_audio(copia / "faixa.wav")
    destino.mkdir()
    for nome in ARQUIVOS:
        shutil.copyfile(copia / nome, destino / nome)
    if resumo(destino) != original:
        raise ValueError("Falha de integridade no destino")
    conferir_audio(destino / "faixa.wav")


@contextmanager
def mysql(motor):
    def executar(*args, entrada=b""):
        return subprocess.run([motor, *args], input=entrada, capture_output=True,
                              check=True, timeout=120).stdout.strip()

    # Sem portas, rede externa, diretórios compartilhados ou credenciais reais.
    cid = executar("run", "--detach", "--pull=never", "--network=none",
                   "--tmpfs", "/var/lib/mysql:rw,size=1g", "-e", "MYSQL_DATABASE=ensaio",
                   "-e", "MYSQL_ALLOW_EMPTY_PASSWORD=yes", IMAGEM, "--skip-networking").decode()
    try:
        def sql(entrada):
            return executar("exec", "-i", cid, "mysql", "--protocol=socket",
                            "-uroot", "-BN", "ensaio", entrada=entrada)

        def exportar():
            return executar("exec", cid, "mysqldump", "--protocol=socket", "-uroot",
                            "--single-transaction", "--set-gtid-purged=OFF",
                            "--no-tablespaces", "ensaio") + b"\n"

        # O banco temporário de instalação também aceita conexões pelo socket.
        for _ in range(90):
            try:
                if (executar("exec", cid, "cat", "/proc/1/comm") == b"mysqld"
                        and sql(b"SELECT VERSION();").startswith(b"8.4.")):
                    break
            except subprocess.CalledProcessError:
                pass
            time.sleep(1)
        else:
            raise RuntimeError("MySQL 8.4 indisponível")
        yield sql, exportar
    finally:
        executar("rm", "-f", "-v", cid)


def ensaiar(motor, raiz):
    copia, destino = raiz / "copia", raiz / "restaurado"
    copia.mkdir()
    with mysql(motor) as (sql, exportar):
        sql(V1.read_bytes() + b"\n" + DADOS)
        if sql(CONSULTA) != ESPERADO:
            raise ValueError("Referências da origem inválidas")
        (copia / "banco.sql").write_bytes(exportar())
        gerar_audio(copia / "faixa.wav")
        original = resumo(copia)
    inicio = time.monotonic()
    recuperar(copia, destino, original)
    with mysql(motor) as (sql, _):
        sql((destino / "banco.sql").read_bytes())
        if sql(CONSULTA) != ESPERADO:
            raise ValueError("Referências restauradas inválidas")
    print(f"MySQL 8.4, referências e áudio conferidos em {time.monotonic() - inicio:.2f} s.")
    print("Ensaio local. Ainda falta testar reprodução no aplicativo e recuperação no Azure.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("motor", choices=["podman", "docker"])
    motor = parser.parse_args().motor
    if not shutil.which(motor):
        raise SystemExit("Instale o motor local escolhido e prepare a imagem MySQL 8.4.")
    with tempfile.TemporaryDirectory() as pasta:
        try:
            ensaiar(motor, Path(pasta))
        except (OSError, subprocess.SubprocessError, RuntimeError, ValueError, wave.Error, EOFError):
            raise SystemExit("Ensaio falhou. Confira imagem, memória, dados e limpeza local.") from None
