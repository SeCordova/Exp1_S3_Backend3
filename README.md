# Desarrollo Backend III - Semana 3

Este proyecto corresponde a la actividad de la semana 3 del ramo Desarrollo Backend III.

La idea del trabajo fue continuar con el proyecto de las semanas anteriores y aplicar Spring Batch para procesar los archivos del sistema antiguo del Banco XYZ.

En esta etapa se trabajó principalmente con procesamiento paralelo, manejo de errores y políticas de tolerancia a fallos.

## Objetivo

El objetivo del proyecto es procesar los datos entregados en los archivos CSV del Banco XYZ utilizando Spring Batch.

Se implementaron los 3 procesos solicitados en la actividad:

- Reporte de transacciones diarias.
- Cálculo de intereses mensuales.
- Generación de estados de cuenta anuales.

Los datos utilizados fueron obtenidos desde el repositorio entregado para la actividad:

https://github.com/KariVillagran/bank_legacy_data

## Funcionamiento del proyecto

El proyecto lee los archivos CSV correspondientes a cada proceso y utiliza Jobs y Steps de Spring Batch para realizar el procesamiento.

Durante la lectura se validan los datos y, si existen registros incorrectos, estos son controlados para evitar que todo el proceso se detenga.

También se utilizan diferentes hilos para realizar parte del procesamiento de manera paralela.

Para esto se configuró un `ThreadPoolTaskExecutor` con 3 hilos.

```text
corePoolSize = 3
maxPoolSize = 3
chunkSize = 5
