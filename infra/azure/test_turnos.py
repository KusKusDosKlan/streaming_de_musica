import contextlib
import io
import json
import unittest
from datetime import date
from unittest.mock import Mock, patch

import conferir_turnos as turnos


class Turnos(unittest.TestCase):
    def setUp(self):
        self.dia = date(2026, 12, 18)
        self.estados = [{"code": "PowerState/deallocated"}]
        self.eventos = [
            {"eventTimestamp": "2026-12-" + hora + "Z", "resourceId": "alvo",
             "operationName": {"value": "Microsoft.Compute/virtualMachines/" + op + "/action"},
             "status": {"value": "Succeeded"}}
            for hora, op in [("18T19:52:00", "start"), ("18T21:02:00", "deallocate"),
                             ("18T21:41:00", "start"), ("19T00:46:00", "deallocate")]
        ]

    def avaliar(self):
        with contextlib.redirect_stdout(io.StringIO()):
            return turnos.conferir(self.dia, "ALVO", self.eventos, self.estados)

    def test_utc_ordem_inversa_e_virada_do_dia(self):
        self.eventos.reverse()
        self.assertTrue(self.avaliar())

    def test_parada_sem_desalocacao(self):
        self.estados[0]["code"] = "PowerState/stopped"
        self.assertFalse(self.avaliar())

    def test_operacao_falhou(self):
        self.eventos[1]["status"]["value"] = "Failed"
        self.assertFalse(self.avaliar())

    def test_horario_errado(self):
        self.eventos[-1]["eventTimestamp"] = "2026-12-19T00:40:00Z"
        self.assertFalse(self.avaliar())

    def test_outra_vm(self):
        self.eventos[1]["resourceId"] = "outra"
        self.assertFalse(self.avaliar())

    def test_horarios_de_18_de_dezembro_com_ensaio_anterior(self):
        # Horários do portal transcritos em UTC. Mantém o alerta para ações extras.
        for evento, horario in zip(self.eventos, [
            "18T19:51:18", "18T21:00:13", "18T21:40:56", "19T00:45:14",
        ]):
            evento["eventTimestamp"] = "2026-12-" + horario + "Z"
        self.assertTrue(self.avaliar())
        self.eventos.extend([
            dict(self.eventos[0], eventTimestamp="2026-12-18T17:17:53Z"),
            dict(self.eventos[1], eventTimestamp="2026-12-18T17:20:38Z"),
        ])
        self.assertFalse(self.avaliar())

    def test_evento_extra(self):
        self.eventos.append(self.eventos[-1])
        self.assertFalse(self.avaliar())

    @patch("sys.argv", ["script", "2020-12-18"])
    @patch("conferir_turnos.subprocess.run")
    def test_somente_leitura(self, run):
        for e in self.eventos:
            e["resourceId"] = ("/subscriptions/sub/resourceGroups/rg-streaming-hml"
                               "/providers/Microsoft.Compute/virtualMachines/vm-streaming-mysql-hml")
            e["eventTimestamp"] = e["eventTimestamp"].replace("2026", "2020")
        run.side_effect = [Mock(stdout=json.dumps(x)) for x in ("sub", self.eventos, self.estados)]
        with contextlib.redirect_stdout(io.StringIO()) as out:
            turnos.main()
        comandos = [c.args[0] for c in run.call_args_list]
        self.assertEqual(len(comandos), 3)
        self.assertEqual(comandos[0][:3], ["az", "account", "show"])
        self.assertEqual(comandos[1][:4], ["az", "monitor", "activity-log", "list"])
        self.assertIn("2020-12-19T03:00:00Z", comandos[1])
        self.assertEqual(comandos[2][:3], ["az", "vm", "get-instance-view"])
        self.assertNotIn("subscriptions", out.getvalue())

    @patch("sys.argv", ["script", "2020-12-18"])
    @patch("conferir_turnos.subprocess.run")
    def test_falha_da_consulta_sem_expor_dados(self, run):
        run.side_effect = OSError("privado")
        with self.assertRaisesRegex(SystemExit, "^Consulta incompleta") as erro:
            turnos.main()
        self.assertNotIn("privado", str(erro.exception))


if __name__ == "__main__":
    unittest.main()
