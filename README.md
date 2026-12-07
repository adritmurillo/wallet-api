# NovaPay Wallet API — Billetera Digital & Transferencias P2P en Tiempo Real

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot 3.5](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-316192?style=for-the-badge&logo=postgresql&logoColor=white)
![Redis 7](https://img.shields.io/badge/Redis-7-DC382D?style=for-the-badge&logo=redis&logoColor=white)
![Python FastAPI](https://img.shields.io/badge/Python_FastAPI-Fraud_Engine-009688?style=for-the-badge&logo=fastapi&logoColor=white)

Plataforma transaccional de **Billetera Digital y Pagos P2P Interoperables** construida con **Java 21** y **Spring Boot 3.5** bajo **Arquitectura Hexagonal (Ports & Adapters)**. Implementa transferencia instantánea por número de celular, control de límite diario y validación SMS OTP en **Redis**, prevención de interbloqueos (*Deadlock-Free Lock Ordering*) en **PostgreSQL**, enmascaramiento de privacidad bancaria (*PII Data Masking*) e interfaz web interactiva.

---

## Características de Ingeniería Bancaria

1. **Precisión Monetaria (`BigDecimal` & `NUMERIC(15,2)`):**
   - Validación estricta de escala decimal (`scale() <= 2`) y monto mínimo de transferencia (`>= S/ 1.00`), eliminando errores de punto flotante.
2. **Prevención de Interbloqueos (*Deadlock-Free Lock Ordering*):**
   - En transferencias concurrentes cruzadas ($A \rightarrow B$ y $B \rightarrow A$ al mismo milisegundo), `PostgresWalletRepositoryAdapter` ordena determinísticamente las actualizaciones por `UUID` (`compareTo < 0`) dentro de la transacción `@Transactional`, haciendo matemáticamente imposible un *Deadlock* en base de datos.
3. **Doble Patrón en Memoria con Redis 7:**
   - **Control de Tope Diario (`RedisDailyLimitAdapter`):** Acumula en $O(1)$ el monto transferido por usuario por día en zona horaria `America/Lima` (`wallet:daily-limit:{fecha}:{celular}`) con `TTL` automático de 24 horas (máximo **S/ 500.00/día**).
   - **Onboarding con Código SMS OTP (`WalletOnboardingService`):** Genera códigos OTP de 6 dígitos almacenados en Redis (`wallet:otp:{celular}`) con expiración automática (`TTL` de 3 minutos) y eliminación inmediata tras su uso (*One-Time Password*).
4. **Privacidad Bancaria (*PII Data Masking*):**
   - Al consultar un número destinatario no agendado (`GET /api/wallets/lookup/{phone}`), el sistema nunca expone el nombre completo ni el saldo: aplica enmascaramiento parcial (`"Maria Lopez"` $\rightarrow$ `"Mar** Lop**"`).
   - En los comprobantes de operación, el teléfono se enmascara dejando visibles únicamente los últimos 3 dígitos (`"*** *** 333"`), acompañado de un **Código de Seguridad de 3 dígitos** y **Número de Operación de 8 dígitos**.
5. **Idempotencia contra Doble Cobro (`Idempotency-Key`):**
   - Si el cliente reintenta la misma transferencia por latencia de red, `TransferRepositoryPort` retorna el comprobante original sin duplicar el débito.
6. **Pago de Servicios Guiado (`@Transactional`) y Códigos QR Dinámicos:**
   - Directorio categorizado por empresa y sub-servicio (ej. *Banco Ripley → Tarjeta Soles / Préstamo Soles*, *Luz del Sur*, *Movistar Fibra*), consulta de cuotas pendientes por DNI/suministro (`GET /api/wallets/bills/lookup`), débito atómico con comprobante unificado en movimientos, y generación/lectura de QR dinámicos (`GET /api/wallets/{phone}/qr`).
7. **Microservicio Antifraude Políglota (Java $\rightarrow$ Python FastAPI) con Degradación Elegante:**
   - Antes de mover fondos, `PythonFraudEngineAdapter` (`RestClient`) consulta al microservicio [`fraud-engine-py`](../fraud-engine-py) en Python/FastAPI para calcular un puntaje de riesgo (`0–100`). Si el servicio Python no está disponible, aplica *fallback* seguro registrando trazabilidad sin interrumpir la billetera.

---

## Arquitectura del Sistema

```mermaid
flowchart LR
    UI["Frontend Web NovaPay\n(/index.html) & Swagger"] -->|"REST API"| Controller["WalletController"]
    Controller -->|"WalletUseCase"| Service["WalletService"]
    Controller --> Onboarding["WalletOnboardingService"]

    subgraph Dominio ["Dominio Puro (Java 21)"]
        Service --> Wallet["Wallet\n(BigDecimal + PII Masking)"]
        Service --> Transfer["Transfer\n(Comprobante + Security Code)"]
    end

    Service -->|"DailyLimitPort"| RedisLimit["RedisDailyLimitAdapter\n(Tope S/ 500 TTL 24h)"]
    Service -->|"FraudCheckPort"| FraudAdapter["PythonFraudEngineAdapter\n(RestClient + Fallback)"]
    FraudAdapter -->|"HTTP :8001"| PyFraud["fraud-engine-py\n(Python + FastAPI)"]
    Onboarding -->|"OTP TTL 3m"| Redis[(Redis 7)]
    RedisLimit --> Redis

    Service -->|"WalletRepositoryPort"| PgWallet["PostgresWalletRepositoryAdapter\n(Anti-Deadlock Ordering)"]
    Service -->|"TransferRepositoryPort"| PgTransfer["PostgresTransferRepositoryAdapter\n(Idempotencia)"]
    Controller --> BillSvc["ServiceBillService\n(@Transactional + Lookup DNI)"]
    PgWallet & PgTransfer & Onboarding & BillSvc --> PG[(PostgreSQL 16\nFlyway V1–V4)]
```

---

## Guía de Ejecución Rápida

### 1. Levantar PostgreSQL 16 y Redis 7 en Docker
```bash
docker compose up -d
```

### 2. Ejecutar Tests Unitarios
```bash
./mvnw test
```

### 3. Iniciar la Aplicación
```bash
./mvnw spring-boot:run
```

### 4. Abrir la Interfaz Web y Swagger UI
* **Aplicación Web Interactiva (NovaPay UI):** `http://localhost:8080/`
  * *Cuentas precargadas (PIN de 6 dígitos: `123456`):*
    * `999888777` — Joaquin Tumba (`S/ 1,250.00`)
    * `911222333` — Maria Lopez (`S/ 340.50`)
    * `922333444` — Carlos Mendoza (`S/ 85.00`)
    * `933444555` — Ana Torres (`S/ 620.00`)
* **Swagger UI (OpenAPI 3):** `http://localhost:8080/swagger-ui/index.html`
