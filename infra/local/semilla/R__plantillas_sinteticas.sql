-- Plantillas de posología para el catálogo sintético (HU-31), según el uso habitual de cada
-- producto en adultos. Sirven para la demostración en el equipo de desarrollo: en una comuna
-- real las crea y revisa su químico farmacéutico, que es quien responde por ellas.
--
-- Una emisión cuya dosis y frecuencia coinciden con una plantilla no necesita la validación
-- del químico farmacéutico (RN-24), salvo que el producto tenga control legal.
--
-- La duración va vacía en los tratamientos crónicos: la fija cada receta. Las indicaciones
-- viajan en el código impreso, así que no pasan de 120 caracteres.
--
-- Lo aplica core con el perfil «local», después del catálogo (R__catalogo_sintetico.sql).

SELECT set_config('midosis.comuna', '13123', true);

INSERT INTO plantilla_posologia (comuna, gtin, cantidad, unidad, frecuencia, duracion_dias, indicaciones, creada_por) VALUES
    -- Losartán 50 mg: hipertensión, una vez al día.
    ('13123', '7802250012344', 1, 'comprimido', 'PT24H', NULL, 'En la mañana, con o sin alimentos.', 'semilla-local'),
    ('13123', '7802250012344', 1, 'comprimido', 'PT12H', NULL, 'En la mañana y en la noche.', 'semilla-local'),

    -- Metformina 850 mg: diabetes tipo 2, con las comidas para reducir las molestias digestivas.
    ('13123', '7802250012405', 1, 'comprimido', 'PT12H', NULL, 'Con el desayuno y con la cena.', 'semilla-local'),
    ('13123', '7802250012405', 1, 'comprimido', 'PT24H', NULL, 'Con el desayuno. Dosis de inicio.', 'semilla-local'),
    ('13123', '7802250012405', 1, 'comprimido', 'PT8H', NULL, 'Con el desayuno, el almuerzo y la cena.', 'semilla-local'),

    -- Atorvastatina 20 mg: colesterol, una vez al día.
    ('13123', '7802250012504', 1, 'comprimido', 'PT24H', NULL, 'En la noche, siempre a la misma hora.', 'semilla-local'),

    -- Enalapril 10 mg: hipertensión, una o dos veces al día.
    ('13123', '7802250012603', 1, 'comprimido', 'PT12H', NULL, 'En la mañana y en la noche.', 'semilla-local'),
    ('13123', '7802250012603', 1, 'comprimido', 'PT24H', NULL, 'En la mañana.', 'semilla-local'),

    -- Amlodipino 5 mg: hipertensión, una vez al día.
    ('13123', '7802250012702', 1, 'comprimido', 'PT24H', NULL, 'En la mañana, con o sin alimentos.', 'semilla-local'),

    -- Omeprazol 20 mg: tratamiento de cuatro semanas o protección gástrica prolongada.
    ('13123', '7802250012801', 1, 'capsula', 'PT24H', 28, 'En ayunas, 30 minutos antes del desayuno. Tragar entera.', 'semilla-local'),
    ('13123', '7802250012801', 1, 'capsula', 'PT24H', NULL, 'En ayunas, 30 minutos antes del desayuno. Tragar entera.', 'semilla-local'),

    -- Levotiroxina 100 mcg: hipotiroidismo, en ayunas y separada de otros medicamentos.
    ('13123', '7802250012900', 1, 'comprimido', 'PT24H', NULL, 'En ayunas, solo con agua, 30 a 60 minutos antes del desayuno.', 'semilla-local'),

    -- Ácido acetilsalicílico 100 mg: prevención cardiovascular, después de comer.
    ('13123', '7802250013006', 1, 'comprimido', 'PT24H', NULL, 'Después del almuerzo.', 'semilla-local'),

    -- Salbutamol 100 mcg: crisis de asma o bronquitis obstructiva, por pocos días.
    ('13123', '7802250013105', 2, 'inhalacion', 'PT6H', 5, 'Agitar antes de usar. Con aerocámara. Si no mejora, consultar.', 'semilla-local'),
    ('13123', '7802250013105', 2, 'inhalacion', 'PT8H', 7, 'Agitar antes de usar. Con aerocámara. Si no mejora, consultar.', 'semilla-local'),

    -- Paracetamol 500 mg: dolor o fiebre, por pocos días.
    ('13123', '7802250013204', 1, 'comprimido', 'PT8H', 5, 'Con agua. No pasar de 8 comprimidos al día.', 'semilla-local'),
    ('13123', '7802250013204', 2, 'comprimido', 'PT8H', 3, 'Con agua. No pasar de 8 comprimidos al día.', 'semilla-local'),
    ('13123', '7802250013204', 1, 'comprimido', 'PT6H', 3, 'Con agua. No pasar de 8 comprimidos al día.', 'semilla-local'),

    -- Clonazepam 0,5 mg (DS 405): igual necesita la validación del químico farmacéutico.
    ('13123', '7802250013303', 1, 'comprimido', 'PT24H', 30, 'Al acostarse. No beber alcohol ni conducir. No suspender de golpe.', 'semilla-local'),
    ('13123', '7802250013303', 1, 'comprimido', 'PT12H', 30, 'En la mañana y al acostarse. No beber alcohol ni conducir.', 'semilla-local'),

    -- Morfina 10 mg (DS 404): dolor intenso, liberación inmediata cada cuatro horas.
    ('13123', '7802250013402', 1, 'comprimido', 'PT4H', 30, 'Cada 4 horas, también de noche. Puede dar estreñimiento.', 'semilla-local'),

    -- Loperamida 2 mg: diarrea aguda, por un máximo de dos días.
    ('13123', '7800007118783', 1, 'comprimido', 'PT8H', 2, 'Beber abundante líquido. Suspender si cede la diarrea.', 'semilla-local'),

    -- Prednisona 20 mg: cursos cortos, en una toma matinal.
    ('13123', '7800007803801', 1, 'comprimido', 'PT24H', 5, 'En la mañana, con el desayuno.', 'semilla-local'),
    ('13123', '7800007803801', 2, 'comprimido', 'PT24H', 5, 'En la mañana, con el desayuno.', 'semilla-local'),

    -- Furosemida 40 mg: edema o insuficiencia cardiaca, temprano para no orinar de noche.
    ('13123', '7800007120250', 1, 'comprimido', 'PT24H', NULL, 'En la mañana, temprano.', 'semilla-local')
ON CONFLICT DO NOTHING;
