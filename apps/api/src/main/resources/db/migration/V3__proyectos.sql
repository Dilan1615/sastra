-- Propietario obligatorio y URL de repositorio única.
-- Orden: comprobar duplicados y crear el índice único, backfill desde la
-- autorización más antigua, limpieza del demo sin autorizaciones, verificación
-- de huérfanos y aplicación de NOT NULL.

DO $$
DECLARE
    duplicadas INTEGER;
BEGIN
    SELECT count(*) INTO duplicadas
    FROM (
        SELECT url_repositorio
        FROM proyecto
        GROUP BY url_repositorio
        HAVING count(*) > 1
    ) grupos;
    IF duplicadas > 0 THEN
        RAISE EXCEPTION 'Hay % URLs de repositorio duplicadas; resuélvalas antes de aplicar V3__proyectos.sql', duplicadas;
    END IF;
END $$;

CREATE UNIQUE INDEX uk_proyecto_url_repositorio ON proyecto (url_repositorio);

UPDATE proyecto p
SET propietario_id = sub.desarrollador_id
FROM (
    SELECT DISTINCT ON (proyecto_id) proyecto_id, desarrollador_id
    FROM autorizacion
    ORDER BY proyecto_id, creado_en ASC, id ASC
) sub
WHERE p.id = sub.proyecto_id
  AND p.propietario_id IS NULL;

DELETE FROM proyecto p
WHERE p.propietario_id IS NULL
  AND p.url_repositorio = 'https://github.com/ejemplo/sastra-demo'
  AND NOT EXISTS (SELECT 1 FROM autorizacion a WHERE a.proyecto_id = p.id);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM proyecto WHERE propietario_id IS NULL) THEN
        RAISE EXCEPTION 'Hay proyectos sin propietario; resuélvalos antes de aplicar V3__proyectos.sql';
    END IF;
END $$;

ALTER TABLE proyecto ALTER COLUMN propietario_id SET NOT NULL;
