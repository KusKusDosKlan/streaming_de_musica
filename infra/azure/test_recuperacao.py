"""Só arquivos locais. A amostra de SQL não é executada nestes testes."""
import io
import tempfile
import unittest
import wave
from contextlib import contextmanager, redirect_stdout
from pathlib import Path
from unittest.mock import Mock, patch

import ensaio_recuperacao as r


class Recuperacao(unittest.TestCase):
    def setUp(self):
        pasta = tempfile.TemporaryDirectory()
        self.addCleanup(pasta.cleanup)
        self.raiz = Path(pasta.name)
        self.copia = self.raiz / "amostra"
        self.copia.mkdir()
        self.destino = self.raiz / "destino"
        self.sql = self.copia / "banco.sql"
        self.sql.write_bytes(r.DADOS)
        self.audio = self.copia / "faixa.wav"
        r.gerar_audio(self.audio)
        self.original = r.resumo(self.copia)

    def restaurar(self):
        r.recuperar(self.copia, self.destino, self.original)

    def test_integridade_e_leitura(self):
        self.restaurar()
        self.assertEqual(r.resumo(self.destino), self.original)
        r.conferir_audio(self.destino / "faixa.wav")

    def test_destino_existente(self):
        self.destino.mkdir()
        self.assertRaises(FileExistsError, self.restaurar)
        self.assertEqual(list(self.destino.iterdir()), [])

    def test_sql_alterado(self):
        self.sql.write_bytes(b"alterado")
        self.assertRaises(ValueError, self.restaurar)
        self.assertFalse(self.destino.exists())

    def test_sql_vazio(self):
        self.sql.write_bytes(b"")
        self.original = r.resumo(self.copia)
        self.assertRaises(ValueError, self.restaurar)

    def test_midia_ausente(self):
        self.audio.unlink()
        self.assertRaises(FileNotFoundError, self.restaurar)

    def test_midia_truncada_mesmo_com_resumo_atualizado(self):
        self.audio.write_bytes(self.audio.read_bytes()[:-10])
        self.original = r.resumo(self.copia)
        self.assertRaises(ValueError, self.restaurar)
        self.assertFalse(self.destino.exists())

    def test_nova_tentativa_apos_corrigir_audio(self):
        self.audio.write_bytes(b"")
        self.original = r.resumo(self.copia)
        with self.assertRaises((EOFError, wave.Error, ValueError)):
            self.restaurar()
        self.assertFalse(self.destino.exists())

        r.gerar_audio(self.audio)
        self.original = r.resumo(self.copia)
        self.restaurar()
        self.assertEqual(r.resumo(self.destino), self.original)

    def test_preserva_faixa_de_recuperacao_anterior(self):
        self.destino.mkdir()
        anterior = self.destino / "faixa.wav"
        anterior.write_bytes(b"anterior")
        self.assertRaises(FileExistsError, self.restaurar)
        self.assertEqual(anterior.read_bytes(), b"anterior")
        self.assertFalse((self.destino / "banco.sql").exists())

    def test_referencia_incorreta_no_destino_simulado(self):
        origem = Mock(return_value=r.ESPERADO)
        destino = Mock(return_value=b"outra.wav")
        instancias = iter([origem, destino])

        @contextmanager
        def simular(motor):
            yield next(instancias), lambda: r.DADOS

        with patch.object(r, "mysql", simular), redirect_stdout(io.StringIO()):
            with self.assertRaisesRegex(ValueError, "restauradas"):
                r.ensaiar("podman", self.raiz)
        self.assertEqual(origem.call_args_list[0].args[0], r.V1.read_bytes() + b"\n" + r.DADOS)
        self.assertEqual(destino.call_args_list[0].args[0], r.DADOS)


if __name__ == "__main__":
    unittest.main()
