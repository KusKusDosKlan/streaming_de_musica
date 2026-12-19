"""Confere os dois turnos de um dia encerrado. Somente leitura."""
import argparse
import json
import subprocess
from datetime import date, datetime, time, timedelta, timezone

BRT = timezone(timedelta(hours=-3))
GRUPO = "rg-streaming-hml"
VM = "vm-streaming-mysql-hml"
ACOES = {
    "microsoft.compute/virtualmachines/start/action": "partida",
    "microsoft.compute/virtualmachines/deallocate/action": "desalocação",
}


def ler(*args):
    saida = subprocess.run(
        ["az", *args, "--only-show-errors", "-o", "json"],
        capture_output=True, check=True, timeout=90,
    )
    return json.loads(saida.stdout)


def conferir(dia, recurso, eventos, estados):
    if len(eventos) >= 1000:
        raise ValueError("Histórico possivelmente incompleto.")
    acoes = []
    for e in eventos:
        if e["resourceId"].lower() != recurso.lower():
            continue
        acao = ACOES.get(e["operationName"]["value"].lower())
        if not acao:
            continue
        instante = datetime.fromisoformat(e["eventTimestamp"].replace("Z", "+00:00"))
        if instante.tzinfo is None:
            raise ValueError("Horário sem fuso.")
        local = instante.astimezone(BRT)
        if local.date() == dia and e["status"]["value"] in ("Succeeded", "Failed", "Canceled"):
            acoes.append((local.time(), acao, e["status"]["value"]))
    acoes.sort()
    for hora, acao, resultado in acoes:
        print(hora.strftime("%Hh%Mmin%S"), acao, resultado)
    liberada = [s["code"] for s in estados if s["code"].startswith("PowerState/")] == [
        "PowerState/deallocated"
    ]
    print("VM desalocada agora:", "sim" if liberada else "não confirmado")
    # Margem de observação para a conclusão no Azure. Não muda a agenda.
    janelas = [
        ("partida", time(12, 40), time(18)),
        ("desalocação", time(18), time(18, 15)),
        ("partida", time(18, 40), time(18, 55)),
        ("desalocação", time(21, 45), time(22)),
    ]
    return liberada and len(acoes) == len(janelas) and all(
        inicio <= hora < fim and tipo == esperado and status == "Succeeded"
        for (hora, tipo, status), (esperado, inicio, fim) in zip(acoes, janelas)
    )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("dia", type=date.fromisoformat, help="AAAA-MM-DD em Brasília")
    dia = parser.parse_args().dia
    inicio = datetime.combine(dia, time.min, BRT).astimezone(timezone.utc)
    if datetime.now(BRT) < datetime.combine(dia, time(22), BRT):
        parser.error("Aguarde o fim dos dois turnos e a margem de conferência.")
    try:
        sub = ler("account", "show", "--query", "id")
        recurso = (f"/subscriptions/{sub}/resourceGroups/{GRUPO}"
                   f"/providers/Microsoft.Compute/virtualMachines/{VM}")
        eventos = ler(
            "monitor", "activity-log", "list", "--subscription", sub,
            "--resource-id", recurso, "--max-events", "1000",
            "--start-time", inicio.strftime("%Y-%m-%dT%H:%M:%SZ"),
            "--end-time", (inicio + timedelta(days=1)).strftime("%Y-%m-%dT%H:%M:%SZ"),
            "--query", "[].{resourceId:resourceId,operationName:operationName,"
            "eventTimestamp:eventTimestamp,status:status}",
        )
        estados = ler("vm", "get-instance-view", "--subscription", sub, "-g", GRUPO,
                      "-n", VM, "--query", "instanceView.statuses")
        ok = conferir(dia, recurso, eventos, estados)
    except (OSError, subprocess.SubprocessError, ValueError, KeyError, TypeError, AttributeError):
        raise SystemExit("Consulta incompleta. Confira Azure CLI, acesso e histórico no portal.") from None
    if not ok:
        raise SystemExit("Confira os eventos e o estado da VM manualmente.")
    print("Horários compatíveis. Confira a origem das ações nos dois fluxos e teste o MySQL.")


if __name__ == "__main__":
    main()
