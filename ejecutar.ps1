$ErrorActionPreference = "Stop"
Write-Host "== Banco XYZ / Spring Batch =="
if (-not (Test-Path "bank_legacy_data-main/data")) {
    Write-Warning "No se encontro bank_legacy_data-main/data. Descarga el repositorio bank_legacy_data o define BANK_DATA_DIR."
}
mvn clean package
java -jar target/bank-batch-1.0.0.jar 2>&1 | Tee-Object -FilePath evidencias\ejecucion-completa.txt
