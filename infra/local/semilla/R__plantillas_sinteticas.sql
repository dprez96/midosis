-- Plantillas de posología para el catálogo sintético (HU-31), según el uso habitual de cada
-- producto en adultos. Sirven para la demostración en el equipo de desarrollo: en una comuna
-- real las crea y revisa su químico farmacéutico, que es quien responde por ellas.
--
-- Una emisión cuya dosis y frecuencia coinciden con una plantilla no necesita la validación
-- del químico farmacéutico (RN-24), salvo que el producto tenga control legal.
--
-- Cada plantilla dice solo la dosis, cada cuánto y si va con las comidas o en ayunas. Eso
-- último va en «momento», que viaja en el código y ancla las alarmas en la rutina del
-- paciente. La duración y la hora del día las fija cada receta: el auxiliar las toma de ella.
--
-- Lo aplica core con el perfil «local», después del catálogo (R__catalogo_sintetico.sql).
-- Borra primero las suyas, para que una versión anterior de esta semilla no deje plantillas.

SELECT set_config('midosis.comuna', '13123', true);

DELETE FROM plantilla_posologia WHERE comuna = '13123' AND creada_por = 'semilla-local';

INSERT INTO plantilla_posologia (comuna, gtin, cantidad, unidad, frecuencia, duracion_dias, indicaciones, momento, creada_por) VALUES
    -- Losartán 50 mg: hipertensión.
    ('13123', '7802250012344', 1, 'comprimido', 'PT24H', NULL, NULL, NULL, 'semilla-local'),
    ('13123', '7802250012344', 1, 'comprimido', 'PT12H', NULL, NULL, NULL, 'semilla-local'),

    -- Metformina 850 mg: diabetes tipo 2, con las comidas para reducir las molestias digestivas.
    ('13123', '7802250012405', 1, 'comprimido', 'PT24H', NULL, NULL, 'con_alimentos', 'semilla-local'),
    ('13123', '7802250012405', 1, 'comprimido', 'PT12H', NULL, NULL, 'con_alimentos', 'semilla-local'),
    ('13123', '7802250012405', 1, 'comprimido', 'PT8H', NULL, NULL, 'con_alimentos', 'semilla-local'),

    -- Atorvastatina 20 mg: colesterol.
    ('13123', '7802250012504', 1, 'comprimido', 'PT24H', NULL, NULL, NULL, 'semilla-local'),

    -- Enalapril 10 mg: hipertensión.
    ('13123', '7802250012603', 1, 'comprimido', 'PT24H', NULL, NULL, NULL, 'semilla-local'),
    ('13123', '7802250012603', 1, 'comprimido', 'PT12H', NULL, NULL, NULL, 'semilla-local'),

    -- Amlodipino 5 mg: hipertensión.
    ('13123', '7802250012702', 1, 'comprimido', 'PT24H', NULL, NULL, NULL, 'semilla-local'),

    -- Omeprazol 20 mg: protección gástrica, antes del desayuno.
    ('13123', '7802250012801', 1, 'capsula', 'PT24H', NULL, NULL, 'en_ayunas', 'semilla-local'),

    -- Levotiroxina 100 mcg: hipotiroidismo, en ayunas.
    ('13123', '7802250012900', 1, 'comprimido', 'PT24H', NULL, NULL, 'en_ayunas', 'semilla-local'),

    -- Ácido acetilsalicílico 100 mg: prevención cardiovascular, después de comer.
    ('13123', '7802250013006', 1, 'comprimido', 'PT24H', NULL, NULL, 'con_alimentos', 'semilla-local'),

    -- Salbutamol 100 mcg: crisis de asma o bronquitis obstructiva.
    ('13123', '7802250013105', 2, 'inhalacion', 'PT6H', NULL, NULL, NULL, 'semilla-local'),
    ('13123', '7802250013105', 2, 'inhalacion', 'PT8H', NULL, NULL, NULL, 'semilla-local'),

    -- Paracetamol 500 mg: dolor o fiebre.
    ('13123', '7802250013204', 1, 'comprimido', 'PT8H', NULL, NULL, NULL, 'semilla-local'),
    ('13123', '7802250013204', 2, 'comprimido', 'PT8H', NULL, NULL, NULL, 'semilla-local'),
    ('13123', '7802250013204', 1, 'comprimido', 'PT6H', NULL, NULL, NULL, 'semilla-local'),

    -- Clonazepam 0,5 mg (DS 405): igual necesita la validación del químico farmacéutico.
    ('13123', '7802250013303', 1, 'comprimido', 'PT24H', NULL, NULL, NULL, 'semilla-local'),
    ('13123', '7802250013303', 1, 'comprimido', 'PT12H', NULL, NULL, NULL, 'semilla-local'),

    -- Morfina 10 mg (DS 404): dolor intenso, liberación inmediata.
    ('13123', '7802250013402', 1, 'comprimido', 'PT4H', NULL, NULL, NULL, 'semilla-local'),

    -- Loperamida 2 mg: diarrea aguda.
    ('13123', '7800007118783', 1, 'comprimido', 'PT8H', NULL, NULL, NULL, 'semilla-local'),

    -- Prednisona 20 mg: con el desayuno.
    ('13123', '7800007803801', 1, 'comprimido', 'PT24H', NULL, NULL, 'con_alimentos', 'semilla-local'),
    ('13123', '7800007803801', 2, 'comprimido', 'PT24H', NULL, NULL, 'con_alimentos', 'semilla-local'),

    -- Furosemida 40 mg: edema o insuficiencia cardiaca.
    ('13123', '7800007120250', 1, 'comprimido', 'PT24H', NULL, NULL, NULL, 'semilla-local')
ON CONFLICT DO NOTHING;
