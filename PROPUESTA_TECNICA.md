# Propuesta técnica — Migración Batch Banco XYZ

## 1. Objetivo

Modernizar tres procesos legacy del Banco XYZ mediante Spring Batch, manteniendo integridad y consistencia de los datos, incorporando validaciones, tolerancia a fallos y procesamiento paralelo.

Los procesos implementados son:

1. **Reporte de transacciones diarias**: lectura de transacciones, validación, detección de anomalías, persistencia y generación de resumen.
2. **Cálculo de intereses mensuales**: lectura de cuentas, validación, aplicación de interés por tipo de producto y persistencia del saldo final.
3. **Estados de cuenta anuales**: consolidación de operaciones anuales y generación de un informe para auditoría.

## 2. Estrategia de escalamiento elegida

Se eligió **Step multi-thread con `ThreadPoolTaskExecutor`**, opción permitida por la actividad. La configuración usa:

- `corePoolSize = 3`
- `maxPoolSize = 3`
- `queueCapacity = 25`
- `chunkSize = 5`
- Prefijo de hilo `Batch-Thread-`

Los lectores se envuelven en `SynchronizedItemStreamReader` para proteger el acceso al `MultiResourceItemReader` durante la ejecución concurrente.

Esta alternativa se escogió porque el proyecto procesa varios CSV homogéneos y permite paralelizar chunks sin agregar la complejidad de administrar rangos de partición. Para un volumen aún mayor o una distribución por nodos, el siguiente paso natural sería migrar a `PartitionStep` + `TaskExecutorPartitionHandler`.

## 3. Tolerancia a fallos

### CustomSkipPolicy

Omite registros que no deben detener el job:

- `FlatFileParseException`
- `InvalidDataException`

El límite se fijó en 1000 omisiones para permitir el procesamiento de los archivos grandes de la semana 3 sin ocultar fallos indefinidos.

### CustomRetryPolicy

Realiza hasta **3 intentos** ante errores transitorios de infraestructura:

- `DataAccessException`
- `CannotCreateTransactionException`

Los errores de datos no se reintentan; se gestionan mediante la política de skip.

### Política de finalización y reejecución

`SkipCountDecider` clasifica el resultado del step:

- `RETRY`: si el step falló y todavía no se reejecutó.
- `COMPLETED_WITH_SKIPS`: si terminó con registros omitidos.
- `COMPLETED`: si finalizó sin omisiones.

## 4. Reglas de consistencia

Se manejan, entre otros, los problemas descritos en los datos legacy:

- formatos de fecha heterogéneos;
- fechas imposibles;
- montos vacíos, negativos o cero;
- tipos de transacción no válidos;
- edades fuera de rango;
- nombres desconocidos;
- descripciones vacías;
- tildes y variaciones de texto en tipos de operación.

## 5. Persistencia

La implementación utiliza una base de datos relacional:

- **H2** por defecto para facilitar la evaluación sin instalaciones adicionales;
- **MySQL** como perfil alternativo.

Las tablas de negocio se crean desde `src/main/resources/schema-business.sql` y la metadata de Spring Batch se inicializa automáticamente.

## 6. Evidencia de paralelismo

Al ejecutar el proyecto, la consola muestra el nombre del hilo en cada línea de log. Deben observarse entradas con nombres como `Batch-Thread-1`, `Batch-Thread-2` y `Batch-Thread-3`, lo que evidencia el procesamiento concurrente.
