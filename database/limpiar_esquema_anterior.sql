USE ferreteria_ricardo;

SET @constraint_name = (
    SELECT CONSTRAINT_NAME
    FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'productos'
      AND COLUMN_NAME = 'idcategoria'
      AND REFERENCED_TABLE_NAME = 'categorias'
    LIMIT 1
);
SET @statement = IF(
    @constraint_name IS NULL,
    'SELECT 1',
    CONCAT('ALTER TABLE `productos` DROP FOREIGN KEY `', REPLACE(@constraint_name, '`', '``'), '`')
);
PREPARE cleanup_statement FROM @statement;
EXECUTE cleanup_statement;
DEALLOCATE PREPARE cleanup_statement;

SET @column_exists = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'productos'
      AND COLUMN_NAME = 'idcategoria'
);
SET @statement = IF(@column_exists = 0, 'SELECT 1', 'ALTER TABLE `productos` DROP COLUMN `idcategoria`');
PREPARE cleanup_statement FROM @statement;
EXECUTE cleanup_statement;
DEALLOCATE PREPARE cleanup_statement;

DROP TABLE IF EXISTS categorias;
DROP TABLE IF EXISTS usuario_permisos;

SET @column_exists = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'usuarios'
      AND COLUMN_NAME = 'permisos_configurados'
);
SET @statement = IF(@column_exists = 0, 'SELECT 1', 'ALTER TABLE `usuarios` DROP COLUMN `permisos_configurados`');
PREPARE cleanup_statement FROM @statement;
EXECUTE cleanup_statement;
DEALLOCATE PREPARE cleanup_statement;
