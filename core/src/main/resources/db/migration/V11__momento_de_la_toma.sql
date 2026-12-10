-- Momento de la toma en las plantillas de posología: en ayunas, con alimentos o al acostarse.
--
-- Hasta ahora «con alimentos» se escribía en las indicaciones, como texto para leer, y el
-- código no lo llevaba en la clave «o»: la aplicación no podía anclar las tomas en las
-- comidas de la rutina del paciente. Ahora es un dato estructurado que viaja en el código.
--
-- Las plantillas existentes quedan sin momento: el químico farmacéutico de cada comuna decide
-- si corresponde, porque las indicaciones son texto libre y no se interpretan.

ALTER TABLE plantilla_posologia
    ADD COLUMN momento TEXT CHECK (momento IN ('en_ayunas', 'con_alimentos', 'al_acostarse'));

-- Dos plantillas que solo difieren en el momento son distintas: se rehace la restricción de
-- unicidad, cuyo nombre lo generó PostgreSQL.
DO $$
DECLARE
    nombre TEXT;
BEGIN
    SELECT conname INTO nombre FROM pg_constraint
    WHERE conrelid = 'plantilla_posologia'::regclass AND contype = 'u';
    EXECUTE format('ALTER TABLE plantilla_posologia DROP CONSTRAINT %I', nombre);
END
$$;

ALTER TABLE plantilla_posologia
    ADD CONSTRAINT plantilla_posologia_unica
    UNIQUE NULLS NOT DISTINCT (comuna, gtin, cantidad, unidad, frecuencia, duracion_dias, indicaciones, momento);
