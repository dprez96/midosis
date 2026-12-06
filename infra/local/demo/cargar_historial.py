"""
Carga en la base local un historial sintético de retiros de la farmacia popular de la comuna
13123, para que la demostración de la demanda proyectada (HU-27) y de la exportación tenga
datos con sentido.

Simula las últimas 16 semanas hasta ayer, en horario de atención:

  - Pacientes crónicos (hipertensión, diabetes, colesterol, tiroides, protección gástrica,
    insuficiencia cardiaca) que retiran cada 30 días. Cerca del 88 % vuelve a tiempo, algunos
    se atrasan unos días y otros dejan de venir. Entran pacientes nuevos cada semana.
  - Tratamientos agudos (dolor, diarrea, crisis de asma, cursos de corticoides).
  - Productos con control legal, siempre validados por el químico farmacéutico.
  - Algunas revocaciones y correcciones, como pasa en un mesón real.

No hay ningún dato de pacientes: el registro de emisión no los guarda (sección 7.7). Los
usuarios que emiten son identificadores sintéticos con el prefijo «demo-».

Volver a correrlo borra el historial anterior y carga uno nuevo, con las fechas al día.

Requiere la base de infra/local/compose.yaml levantada y core corrido una vez con el perfil
local (que crea las tablas y el catálogo). Desde la raíz del repositorio:

    python infra/local/demo/cargar_historial.py
"""

from __future__ import annotations

import json
import random
import subprocess
import sys
from dataclasses import dataclass, field
from datetime import date, datetime, time, timedelta
from pathlib import Path
from zoneinfo import ZoneInfo

RAIZ = Path(__file__).resolve().parents[3]
COMPOSE = RAIZ / "infra" / "local" / "compose.yaml"
ZONA = ZoneInfo("America/Santiago")
COMUNA = "13123"
PUNTO = "CL-FP-13123-01"
KID = "prueba-1"
CONSENTIMIENTO = "2026-10-v1"
SEMANAS = 16
CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

AUXILIARES = ["demo-auxiliar-1", "demo-auxiliar-2", "demo-auxiliar-3"]
QF = "demo-qf-1"


@dataclass(frozen=True)
class Producto:
    gtin: str
    tomas_al_dia: float
    unidades_por_toma: float = 1
    control_legal: bool = False


LOSARTAN = Producto("7802250012344", 1)
METFORMINA = Producto("7802250012405", 2)
ATORVASTATINA = Producto("7802250012504", 1)
ENALAPRIL = Producto("7802250012603", 2)
AMLODIPINO = Producto("7802250012702", 1)
OMEPRAZOL = Producto("7802250012801", 1)
LEVOTIROXINA = Producto("7802250012900", 1)
ASPIRINA = Producto("7802250013006", 1)
SALBUTAMOL = Producto("7802250013105", 4, 2)
PARACETAMOL = Producto("7802250013204", 3)
CLONAZEPAM = Producto("7802250013303", 1, control_legal=True)
MORFINA = Producto("7802250013402", 6, control_legal=True)
LOPERAMIDA = Producto("7800007118783", 3)
PREDNISONA = Producto("7800007803801", 1)
FUROSEMIDA = Producto("7800007120250", 1)

# Combinaciones habituales en los pacientes crónicos, con su peso relativo.
CRONICOS: list[tuple[list[Producto], int]] = [
    ([LOSARTAN], 14),
    ([LOSARTAN, AMLODIPINO], 8),
    ([ENALAPRIL], 7),
    ([METFORMINA], 9),
    ([METFORMINA, ATORVASTATINA], 8),
    ([LOSARTAN, METFORMINA, ATORVASTATINA, ASPIRINA], 6),
    ([ATORVASTATINA], 5),
    ([LEVOTIROXINA], 7),
    ([OMEPRAZOL], 4),
    ([FUROSEMIDA, ENALAPRIL], 3),
    ([AMLODIPINO], 4),
    ([CLONAZEPAM], 3),
]

# Agudos: producto, días de tratamiento y retiros por semana en promedio.
AGUDOS: list[tuple[Producto, int, float]] = [
    (PARACETAMOL, 5, 18),
    (LOPERAMIDA, 2, 6),
    (PREDNISONA, 5, 5),
    (SALBUTAMOL, 5, 4),
    (OMEPRAZOL, 28, 4),
    (MORFINA, 30, 0.6),
]


@dataclass
class Retiro:
    cuando: datetime
    lineas: list[dict]
    autor: str
    validada: bool
    motivos: list[str] = field(default_factory=list)
    id: str = ""


def ulid(cuando: datetime, azar: random.Random) -> str:
    """El jti: 48 bits de milisegundos y 80 de azar, en Crockford, como el contrato."""
    ms = int(cuando.timestamp() * 1000)
    tiempo = "".join(CROCKFORD[(ms >> (5 * i)) & 31] for i in reversed(range(10)))
    return tiempo + "".join(azar.choice(CROCKFORD) for _ in range(16))


def hora_de_atencion(dia: date, azar: random.Random) -> datetime | None:
    """De lunes a viernes de 9:00 a 17:30 y el sábado de 9:00 a 13:00. El domingo, cerrado."""
    if dia.weekday() == 6:
        return None
    fin = 13 * 60 if dia.weekday() == 5 else 17 * 60 + 30
    minuto = azar.randint(9 * 60, fin - 1)
    return datetime.combine(dia, time(minuto // 60, minuto % 60, azar.randint(0, 59)), ZONA)


def linea(p: Producto, duracion: int, cobertura: int) -> dict:
    tomas = round(p.tomas_al_dia * cobertura)
    return {"gtin": p.gtin, "du": duracion, "e": tomas, "co": cobertura, "u": tomas * p.unidades_por_toma}


CONTROL_LEGAL = {CLONAZEPAM.gtin: "Clonazepam 0,5 mg: producto sujeto a control legal (DS405).",
                 MORFINA.gtin: "Morfina 10 mg: producto sujeto a control legal (DS404)."}


def motivos_de(productos: list[Producto]) -> list[str]:
    return [CONTROL_LEGAL[p.gtin] for p in productos if p.control_legal]


def simular(hoy: date, azar: random.Random) -> list[Retiro]:
    inicio = hoy - timedelta(weeks=SEMANAS)
    retiros: list[Retiro] = []

    def registrar(dia: date, productos: list[Producto], duracion: int, cobertura: int) -> None:
        cuando = hora_de_atencion(dia, azar)
        if cuando is None:
            cuando = hora_de_atencion(dia + timedelta(days=1), azar)
        if cuando is None or cuando.date() >= hoy:
            return
        motivos = motivos_de(productos)
        retiros.append(Retiro(
            cuando=cuando,
            lineas=[linea(p, duracion, cobertura) for p in productos],
            autor=QF if motivos and azar.random() < 0.5 else azar.choice(AUXILIARES),
            validada=bool(motivos),
            motivos=motivos,
        ))

    # Crónicos: los que ya venían antes del período y los que entran en él.
    combinaciones = [c for c, _ in CRONICOS]
    pesos = [w for _, w in CRONICOS]
    pacientes = 420
    for i in range(pacientes):
        productos = azar.choices(combinaciones, pesos)[0]
        duracion = azar.choice([90, 180, 180, 365])
        if i < 330:
            dia = inicio + timedelta(days=azar.randint(0, 29))
        else:
            dia = inicio + timedelta(days=azar.randint(30, SEMANAS * 7 - 1))
        cubierto = 0
        while dia < hoy and cubierto < duracion:
            cobertura = min(30, duracion - cubierto)
            registrar(dia, productos, duracion, cobertura)
            cubierto += cobertura
            # Cerca del 88 % vuelve; de los que vuelven, algunos se atrasan unos días.
            if azar.random() > 0.88:
                break
            dia += timedelta(days=cobertura + max(-2, round(azar.gauss(0.5, 2))))
            if cubierto >= duracion and azar.random() < 0.9:
                # Termina la receta y la renueva con el médico: sigue retirando.
                duracion, cubierto = azar.choice([90, 180, 365]), 0

    # Agudos: llegan al azar cada día, con más demanda de paracetamol en invierno.
    dia = inicio
    while dia < hoy:
        for producto, duracion, por_semana in AGUDOS:
            esperados = por_semana / 6
            for _ in range(sum(1 for _ in range(12) if azar.random() < esperados / 12)):
                registrar(dia, [producto], duracion, duracion)
        dia += timedelta(days=1)

    retiros.sort(key=lambda r: r.cuando)
    for r in retiros:
        r.id = ulid(r.cuando, azar)
    return retiros


def literal(texto: str | None) -> str:
    return "NULL" if texto is None else "'" + texto.replace("'", "''") + "'"


def marca(cuando: datetime) -> str:
    return literal(cuando.isoformat())


def sql(retiros: list[Retiro], azar: random.Random, hoy: date) -> str:
    filas = []
    revocadas = set(azar.sample(range(len(retiros)), k=max(1, len(retiros) // 60)))
    for i, r in enumerate(retiros):
        revocada = i in revocadas
        filas.append(
            "(" + ", ".join([
                literal(r.id), literal(COMUNA), literal(PUNTO), marca(r.cuando),
                marca(r.cuando + timedelta(hours=72)), literal(r.autor), literal(KID), literal(CONSENTIMIENTO),
                marca(r.cuando - timedelta(seconds=40)), literal(json.dumps(r.lineas)) + "::jsonb",
                marca(r.cuando + timedelta(minutes=azar.randint(2, 25))) if revocada else "NULL",
                literal(azar.choice(AUXILIARES + [QF])) if revocada else "NULL",
                literal(azar.choice([
                    "Posología mal registrada", "Producto equivocado", "El paciente no se llevó el medicamento",
                    "Código emitido dos veces",
                ])) if revocada else "NULL",
                literal(QF) if r.validada else "NULL",
                marca(r.cuando - timedelta(seconds=90)) if r.validada else "NULL",
                literal(json.dumps(r.motivos)) + "::jsonb" if r.validada else "NULL",
            ]) + ")"
        )

    # Correcciones: un reemplazo emitido unos días después por el químico farmacéutico.
    correcciones = []
    candidatas = [i for i, r in enumerate(retiros) if i not in revocadas and len(r.lineas) == 1]
    for i in azar.sample(candidatas, k=min(6, len(candidatas))):
        original = retiros[i]
        cuando = original.cuando + timedelta(days=azar.randint(1, 4), hours=azar.randint(0, 3))
        if cuando.date() >= hoy:
            continue
        reemplazo = Retiro(cuando=cuando, lineas=original.lineas, autor=QF, validada=False, id=ulid(cuando, azar))
        lineas_sin_entrega = [dict(l, e=0, u=0) for l in reemplazo.lineas]
        filas.append(
            "(" + ", ".join([
                literal(reemplazo.id), literal(COMUNA), literal(PUNTO), marca(cuando),
                marca(cuando + timedelta(hours=72)), literal(QF), literal(KID), literal(CONSENTIMIENTO),
                marca(cuando - timedelta(seconds=40)), literal(json.dumps(lineas_sin_entrega)) + "::jsonb",
                "NULL", "NULL", "NULL", "NULL", "NULL", "NULL",
            ]) + ")"
        )
        correcciones.append("(" + ", ".join([
            literal(original.id), literal(reemplazo.id), literal(COMUNA),
            literal(azar.choice(["Dosis mal transcrita", "Frecuencia equivocada", "Cambio de indicación del médico"])),
            literal(azar.choice(["continuar", "suspender"])), literal(QF), marca(cuando),
        ]) + ")")

    partes = [
        "BEGIN;",
        f"SELECT set_config('midosis.comuna', '{COMUNA}', true);",
        "DELETE FROM correccion WHERE corregida_por LIKE 'demo-%';",
        "DELETE FROM emision WHERE emitida_por LIKE 'demo-%';",
    ]
    for inicio in range(0, len(filas), 500):
        partes.append(
            "INSERT INTO emision (id, comuna, punto, emitida_en, expira_en, emitida_por, kid, consentimiento_version, "
            "consentimiento_en, productos, revocada_en, revocada_por, motivo_revocacion, validada_por, validada_en, "
            "motivos_validacion) VALUES\n" + ",\n".join(filas[inicio:inicio + 500]) + ";"
        )
    if correcciones:
        partes.append(
            "INSERT INTO correccion (original, reemplazo, comuna, motivo, instruccion, corregida_por, corregida_en) VALUES\n"
            + ",\n".join(correcciones) + ";"
        )
    partes.append("COMMIT;")
    return "\n".join(partes) + "\n"


def main() -> int:
    azar = random.Random(20261211)
    hoy = datetime.now(ZONA).date()
    retiros = simular(hoy, azar)
    texto = sql(retiros, azar, hoy)
    resultado = subprocess.run(
        ["docker", "compose", "-f", str(COMPOSE), "exec", "-T", "postgres",
         "psql", "-v", "ON_ERROR_STOP=1", "-q", "-U", "midosis_dueno", "-d", "midosis"],
        input=texto.encode("utf-8"), capture_output=True,
    )
    if resultado.returncode != 0:
        print(resultado.stderr.decode("utf-8", "replace"), file=sys.stderr)
        print("No se pudo cargar el historial. ¿Está levantada la base y corrió core una vez?", file=sys.stderr)
        return 1
    unidades = sum(l["u"] for r in retiros for l in r.lineas)
    print(f"Historial cargado: {len(retiros)} retiros entre el "
          f"{(hoy - timedelta(weeks=SEMANAS)):%d-%m} y ayer, {unidades:,.0f} unidades.".replace(",", "."))
    return 0


if __name__ == "__main__":
    sys.exit(main())
