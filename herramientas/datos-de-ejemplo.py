"""Llena una base de Kren (esquema v9, ya creada por la app con su catálogo) con datos inventados,
para las capturas de docs/capturas/. Uso: python3 -I herramientas/datos-de-ejemplo.py finanzas.db
Solo sobre la base del tipo de build `pruebas`, nunca sobre la de la app real (ver docs/README.md)."""
import sqlite3, sys, datetime as dt
db = sqlite3.connect(sys.argv[1]); c = db.cursor()
c.execute("PRAGMA foreign_keys=ON")
assert c.execute("SELECT COUNT(*) FROM movimiento").fetchone()[0] == 0, "la base ya tiene movimientos"
cat = {n: i for i, n in c.execute("SELECT id, nombre FROM cuenta")}
def dia(s): return (dt.date.fromisoformat(s) - dt.date(1970, 1, 1)).days
ahora_ms = int(dt.datetime(2026, 12, 22, 9, 0).timestamp() * 1000)
def cuenta(nombre, tipo, term=None):
    c.execute("INSERT INTO cuenta (nombre,tipo,archivada,orden,terminacion) VALUES (?,?,0,(SELECT MAX(orden)+1 FROM cuenta),?)", (nombre, tipo, term))
    return c.lastrowid
efectivo = cat["Efectivo"]
debito = cuenta("BBVA Débito", "ACTIVO", "4821")
nu = cuenta("Nu", "PASIVO", "0917")
c.execute("INSERT INTO tarjeta (cuenta_id,linea_centavos,dia_corte,dia_limite,tasa_anual) VALUES (?,?,?,?,NULL)", (nu, 3_500_000, 3, 23))
def mov(fecha, desc, cargo, abono, pesos, meses=None):
    cent = round(pesos * 100)
    c.execute("INSERT INTO movimiento (fecha,descripcion,creado_en,meses) VALUES (?,?,?,?)", (dia(fecha), desc, ahora_ms, meses))
    m = c.lastrowid
    c.executemany("INSERT INTO asiento (movimiento_id,cuenta_id,centavos) VALUES (?,?,?)", [(m, cargo, cent), (m, abono, -cent)])
cap = cat["Saldos iniciales"]
mov("2026-11-01", "Saldo inicial", debito, cap, 9_200)
mov("2026-11-01", "Saldo inicial", efectivo, cap, 1_500)
g = lambda f, d, categoria, desde, p, meses=None: mov(f, d, cat[categoria], desde, p, meses)
i = lambda f, d, categoria, hacia, p: mov(f, d, hacia, cat[categoria], p)
i("2026-11-15", "Quincena", "Sueldo", debito, 14_000)
i("2026-11-30", "Quincena", "Sueldo", debito, 14_000)
g("2026-11-01", "Renta diciembre", "Renta o hipoteca", debito, 8_500)
g("2026-11-08", "Walmart", "Súper y despensa", nu, 1_842.60)
g("2026-11-12", "Tacos El Güero", "Comida fuera", efectivo, 236)
g("2026-11-14", "Netflix", "Suscripciones", nu, 299)
g("2026-11-18", "Pemex", "Gasolina", debito, 950)
g("2026-11-22", "Laptop", "Educación", nu, 12_000, 6)
g("2026-11-25", "CFE", "Luz, agua y gas", debito, 648)
g("2026-11-28", "Uber", "Transporte", nu, 154.30)
g("2026-12-02", "Chedraui", "Súper y despensa", debito, 1_265.40)
g("2026-12-05", "Cinépolis", "Entretenimiento", nu, 380)
g("2026-12-06", "Izzi", "Internet y teléfono", debito, 549)
g("2026-12-08", "Café", "Comida fuera", efectivo, 85)
g("2026-12-09", "Farmacia", "Salud", nu, 312.50)
g("2026-12-10", "Uber", "Transporte", nu, 118.90)
g("2026-12-12", "Tacos El Güero", "Comida fuera", efectivo, 198)
g("2026-12-14", "Netflix", "Suscripciones", nu, 299)
i("2026-12-15", "Quincena", "Sueldo", debito, 14_000)
g("2026-12-16", "Soriana", "Súper y despensa", debito, 1_418.70)
g("2026-12-18", "Pemex", "Gasolina", debito, 900)
g("2026-12-19", "Regalos", "Entretenimiento", nu, 860)
g("2026-12-21", "Pizza", "Comida fuera", efectivo, 289)
c.execute("""INSERT INTO estado_de_cuenta (tarjeta_id,fecha_corte,fecha_limite,pago_sin_intereses,pago_minimo,corte_predicho,limite_predicho,capturado_en)
             VALUES (?,?,?,?,?,NULL,NULL,?)""", (nu, dia("2026-12-03"), dia("2026-12-23"), 449_590, 82_000, ahora_ms))
def fijo(nombre, clase, pesos, categoria, periodo, inicio, proxima, cada=None, d1=None, d2=None, cuenta_id=None):
    c.execute("""INSERT INTO recurrente (nombre,clase,monto_centavos,categoria_id,periodo,cada,primer_dia,segundo_dia,inicio,proxima,cuenta_id)
                 VALUES (?,?,?,?,?,?,?,?,?,?,?)""", (nombre, clase, round(pesos * 100), cat[categoria], periodo, cada, d1, d2, dia(inicio), dia(proxima), cuenta_id))
fijo("Quincena", "INGRESO", 14_000, "Sueldo", "DOS_VECES_AL_MES", "2026-11-15", "2026-12-30", d1=15, d2=30, cuenta_id=debito)
fijo("Renta", "GASTO", 8_500, "Renta o hipoteca", "MESES", "2026-11-01", "2027-01-01", cada=1, cuenta_id=debito)
fijo("CFE", "GASTO", 650, "Luz, agua y gas", "MESES", "2026-11-25", "2027-01-25", cada=2, cuenta_id=debito)
fijo("Netflix", "GASTO", 299, "Suscripciones", "MESES", "2026-11-14", "2027-01-14", cada=1, cuenta_id=nu)
c.execute("INSERT INTO tope_categoria VALUES (?,?)", (cat["Comida fuera"], 120_000))
c.execute("INSERT INTO tope_categoria VALUES (?,?)", (cat["Súper y despensa"], 400_000))
def meta(nombre, objetivo, aportes, limite):
    c.execute("INSERT INTO meta_ahorro (nombre,objetivo_centavos,apartado_centavos,fecha_limite,reservar_de_disponible,archivada) VALUES (?,?,?,?,0,0)",
              (nombre, objetivo * 100, sum(p for _, p in aportes) * 100, dia(limite)))
    m = c.lastrowid
    c.executemany("INSERT INTO aporte_meta (meta_id,fecha,centavos) VALUES (?,?,?)", [(m, dia(f), p * 100) for f, p in aportes])
meta("Viaje a Oaxaca", 15_000, [("2026-11-15", 2_000), ("2026-11-30", 2_500), ("2026-12-16", 1_700)], "2027-04-01")
meta("Fondo de emergencia", 30_000, [("2026-11-15", 6_000), ("2026-12-16", 5_500)], "2027-12-31")
db.commit()
print("movimientos:", c.execute("SELECT COUNT(*) FROM movimiento").fetchone()[0],
      "| asientos suman:", c.execute("SELECT SUM(centavos) FROM asiento").fetchone()[0])
