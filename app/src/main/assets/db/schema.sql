CREATE TABLE IF NOT EXISTS medicamentos (
    id                    INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre                TEXT    NOT NULL UNIQUE,
    principio_activo      TEXT    NOT NULL,
    categoria             TEXT    NOT NULL,
    concentracion         TEXT,
    dosis_mg              REAL,
    dosis_max_unidad_mg   REAL,
    dosis_max_diaria_mg   REAL,
    unidades_dia_habitual INTEGER NOT NULL DEFAULT 1,
    dosis_sugerida        TEXT,
    momento_comida        TEXT    NOT NULL DEFAULT 'INDIFERENTE'
                          CHECK (momento_comida IN ('ANTES', 'DURANTE', 'DESPUES', 'INDIFERENTE')),
    requiere_receta       INTEGER NOT NULL DEFAULT 0,
    descripcion           TEXT    NOT NULL,
    consejos              TEXT
);

CREATE INDEX IF NOT EXISTS idx_medicamentos_principio ON medicamentos (principio_activo);

CREATE TABLE IF NOT EXISTS interacciones (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    principio_a  TEXT NOT NULL,
    principio_b  TEXT NOT NULL,
    nivel_riesgo TEXT NOT NULL CHECK (nivel_riesgo IN ('PRECAUCION', 'PELIGRO')),
    explicacion  TEXT NOT NULL,
    UNIQUE (principio_a, principio_b)
);

CREATE TABLE IF NOT EXISTS recordatorios (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    medicamento      TEXT    NOT NULL,
    frecuencia_horas INTEGER NOT NULL CHECK (frecuencia_horas BETWEEN 1 AND 24),
    duracion_dias    INTEGER NOT NULL CHECK (duracion_dias BETWEEN 1 AND 365),
    intervalo_dias   INTEGER NOT NULL DEFAULT 1 CHECK (intervalo_dias BETWEEN 1 AND 30),
    momento_comida   TEXT    NOT NULL DEFAULT 'INDIFERENTE'
                     CHECK (momento_comida IN ('ANTES', 'DURANTE', 'DESPUES', 'INDIFERENTE')),
    hora_inicio      TEXT    NOT NULL,
    fecha_inicio     TEXT    NOT NULL,
    notas            TEXT,
    horas_fijas      TEXT,
    activo           INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS tomas (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    recordatorio_id INTEGER NOT NULL,
    medicamento    TEXT    NOT NULL,
    programada     TEXT    NOT NULL,
    estado         TEXT    NOT NULL CHECK (estado IN ('TOMADA', 'OMITIDA')),
    registrada     TEXT    NOT NULL,
    UNIQUE (recordatorio_id, programada)
);

CREATE TABLE IF NOT EXISTS botiquin (
    medicamento_id INTEGER PRIMARY KEY,
    agregado       TEXT    NOT NULL
);
