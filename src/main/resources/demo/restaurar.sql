-- Deja Bar La Plaza como el primer día. Lo ejecuta RestauradorDemo, solo con el perfil "demo".
-- Las fechas se calculan desde ahora, así el informe de los últimos 7 días siempre tiene opiniones.

-- Si coinciden dos restauraciones (dos instancias en un despliegue), la segunda espera a la primera
select id from negocio where id = '6f1c2a3e-0000-4000-8000-000000000001' for update;

delete from opinion where negocio_id = '6f1c2a3e-0000-4000-8000-000000000001';
delete from resumen_ia where negocio_id = '6f1c2a3e-0000-4000-8000-000000000001';
delete from miembro
where negocio_id = '6f1c2a3e-0000-4000-8000-000000000001'
  and usuario_id <> '6f1c2a3e-0000-4000-8000-0000000000a1';

insert into opinion (negocio_id, puntuacion, comentario, creada_en, tema, sentimiento, urgente, estado_ia, clasificada_en)
select '6f1c2a3e-0000-4000-8000-000000000001', o.puntuacion, o.comentario, now() - o.hace,
       o.tema, o.sentimiento, o.urgente,
       case when o.comentario is null then 'OMITIDA' else 'HECHA' end,
       case when o.comentario is null then null else now() end
from (values
    (5, 'Las tostadas de jamón, espectaculares. Volveremos.',            interval '2 hours',       'CALIDAD',  'POSITIVO', false),
    (4, 'Muy buen café y trato cercano. La terraza se llena pronto.',    interval '5 hours',       'ATENCION', 'POSITIVO', false),
    (2, 'Esperamos 25 minutos un sábado para que nos tomaran nota.',     interval '1 day',         'ESPERA',   'NEGATIVO', false),
    (5, null,                                                            interval '1 day 3 hours', null,       null,       false),
    (3, 'La comida bien, pero el baño estaba sin jabón.',                interval '2 days',        'LIMPIEZA', 'NEGATIVO', true),
    (5, 'El menú del día tiene una relación calidad-precio muy buena.',  interval '3 days',        'PRECIO',   'POSITIVO', false),
    (1, 'Nos cobraron dos cervezas de más y no nos lo corrigieron.',     interval '4 days',        'PRECIO',   'NEGATIVO', true),
    (4, 'Raciones generosas. Un poco de ruido a la hora de comer.',      interval '5 days',        'CALIDAD',  'POSITIVO', false),
    (2, 'Otra vez mucha espera en la terraza el sábado por la noche.',   interval '6 days',        'ESPERA',   'NEGATIVO', false),
    (5, 'Camareros muy atentos con mi hijo celíaco.',                    interval '8 days',        'ATENCION', 'POSITIVO', false),
    (4, null,                                                            interval '9 days',        null,       null,       false),
    (5, 'El mejor salmorejo de Almendralejo.',                           interval '12 days',       'CALIDAD',  'POSITIVO', false)
) as o (puntuacion, comentario, hace, tema, sentimiento, urgente);

-- Resumen de ejemplo para enseñar el panel sin clave de API. La huella 'EJEMPLO' hace que el panel lo diga
-- y que, si hay clave, la IA escriba uno de verdad en su lugar.
insert into resumen_ia (negocio_id, dias, huella, texto)
values
    ('6f1c2a3e-0000-4000-8000-000000000001', 7, 'EJEMPLO',
     'Lo que más se repite es la espera de los sábados: 2 personas se quejan, y una esperó 25 minutos a que le tomaran nota. Atiende cuanto antes dos avisos: a un cliente le cobraron dos cervezas de más y no se lo corrigieron, y otro encontró el baño sin jabón. Lo que más gusta es la comida, sobre todo las tostadas de jamón, las raciones y el precio del menú del día.'),
    ('6f1c2a3e-0000-4000-8000-000000000001', 30, 'EJEMPLO',
     'Lo que más se repite como queja es la espera de los sábados, con 2 opiniones. Tienes dos avisos urgentes: un cobro de dos cervezas de más que no se corrigió y el baño sin jabón. A favor, gustan mucho la comida, con el salmorejo y las tostadas de jamón a la cabeza, y el trato: una familia destaca la atención a su hijo celíaco.'),
    ('6f1c2a3e-0000-4000-8000-000000000001', 90, 'EJEMPLO',
     'Lo que más se repite como queja es la espera de los sábados, con 2 opiniones. Tienes dos avisos urgentes: un cobro de dos cervezas de más que no se corrigió y el baño sin jabón. A favor, gustan mucho la comida, con el salmorejo y las tostadas de jamón a la cabeza, y el trato: una familia destaca la atención a su hijo celíaco.');
