# PequeGest – Gestión del Jardín Infantil "Pequeños Exploradores"

Proyecto EFT de **BDY1103 Taller de Base de Datos**. Es una aplicación fullstack que integra:

| Capa | Tecnología | Qué hace |
|---|---|---|
| Frontend | Thymeleaf + Bootstrap + Chart.js | Panel con gráficos, buscador y filtros, matrícula, asistencia, pagos, proceso mensual, fichas y auditoría |
| Seguridad | Spring Security | Login con roles directora / educadora |
| Backend | Spring Boot 3 (Java 17) | API REST `/api/...` + controladores web; llama al PL/SQL y hace CRUD en MongoDB |
| BD relacional | Oracle (PL/SQL) | Lógica de negocio: package, procedimientos, funciones, triggers |
| BD NoSQL | MongoDB Atlas | Fichas de los niños (salud, contactos, autorizados, observaciones) |

**Problema de negocio:** el jardín necesita controlar los cupos de cada nivel, registrar la asistencia diaria y las mensualidades, y calcular cada mes cuánto debe pagar cada apoderado: mensualidad, 10% de descuento por hermano, meses adeudados y 2% de recargo por cada mes de deuda. También necesita detectar niños con asistencia baja o morosidad. Además debe guardar la ficha de cada niño (alergias, contactos de emergencia, quién lo puede retirar y observaciones de las educadoras), que es información variable y anidada.

---

## 1. Estructura

```
pequegest/
├── database/
│   ├── oracle/
│   │   ├── 01_ddl.sql                     tablas
│   │   ├── 02_funciones_procedimientos.sql funciones y procedimientos almacenados
│   │   ├── 03_package.sql                 PKG_JARDIN (público / privado)
│   │   ├── 04_triggers.sql                triggers de fila y de sentencia
│   │   ├── 05_datos.sql                   datos de prueba (mar–nov 2026)
│   │   └── 06_pruebas.sql                 pruebas para el informe y la defensa
│   └── mongodb/
│       └── fichas_ninos.js                modelo + CRUD en mongosh
└── app/                                   proyecto Spring Boot (abrir en IntelliJ / VS Code)
    ├── pom.xml
    ├── api-pruebas.http                   pruebas de la API REST
    └── src/main/...
```

---

## 2. Instalar la base de datos Oracle

1. Crear el usuario (como SYSTEM o ADMIN). Esto solo hace falta si no usan uno existente:
   ```sql
   CREATE USER jardin IDENTIFIED BY jardin DEFAULT TABLESPACE users QUOTA UNLIMITED ON users;
   GRANT CREATE SESSION, CREATE TABLE, CREATE PROCEDURE, CREATE TRIGGER, CREATE SEQUENCE TO jardin;
   ```
2. Conectarse como `JARDIN` en SQL Developer y ejecutar **en este orden** con F5 (Ejecutar script):
   `01_ddl.sql` → `02_funciones_procedimientos.sql` → `03_package.sql` → `04_triggers.sql` → `05_datos.sql` → `06_pruebas.sql`

   Los triggers van **antes** que los datos, para que los cupos de cada nivel se calculen solos.
3. Si algo queda inválido, revisarlo con: `SELECT object_name, object_type FROM user_objects WHERE status = 'INVALID';`

## 3. Instalar MongoDB Atlas

1. Crear un cluster gratuito (M0) y un usuario de base de datos. En *Network Access*, agregar su IP.
2. En Atlas → *Connect* → *Shell* (o en Compass → *Mongosh*), ejecutar el contenido de `database/mongodb/fichas_ninos.js`.
   El script crea la base `jardin_bd` y la colección `fichas_ninos` con validación de esquema, y ejecuta el CRUD completo.

## 4. Ejecutar la aplicación

Variables de entorno (Windows PowerShell):
```powershell
$env:ORACLE_URL="jdbc:oracle:thin:@localhost:1521/XEPDB1"
$env:ORACLE_USER="JARDIN"
$env:ORACLE_PASSWORD="jardin"
$env:MONGODB_URI="mongodb+srv://USUARIO:CLAVE@cluster0.xxxxx.mongodb.net/?retryWrites=true&w=majority"
cd app
mvn spring-boot:run
```
- Con **Oracle Cloud + Wallet**: `ORACLE_URL=jdbc:oracle:thin:@NOMBRE_high?TNS_ADMIN=C:/ruta/Wallet_NOMBRE`
- En IntelliJ, las variables se ponen en *Run → Edit Configurations → Environment variables*.
- Abrir **http://localhost:8080** e iniciar sesión:

| Usuario | Contraseña | Puede |
|---|---|---|
| `directora` | `directora123` | Todo: matrícula, pagos, proceso mensual, auditoría |
| `educadora` | `educadora123` | Ver niños, registrar asistencia y manejar fichas |

La API REST usa los mismos usuarios con HTTP Basic (ver `api-pruebas.http`).

---

## 5. Dónde está cada indicador de la pauta

| Pauta | Dónde está |
|---|---|
| RECORD | `r_resumen_nino` (body de `PKG_JARDIN`), usado en `sp_generar_resumen` |
| VARRAY | `t_pagos_anio VARRAY(12)` en `fn_cargar_pagos` / `fn_meses_adeudados` |
| Cursor sin parámetros | `c_niveles` (package) y `c_ultimo_periodo` (`sp_actualizar_morosos`) |
| Cursor con parámetros + loops anidados | `c_ninos(cp_id_nivel, cp_fin_periodo)` dentro del loop de `c_niveles`, y `c_pagos(cp_id_nino, cp_anio)` |
| Excepciones predefinidas | `NO_DATA_FOUND`, `DUP_VAL_ON_INDEX`, `ZERO_DIVIDE`, `OTHERS` |
| Excepciones de usuario | `e_periodo_invalido`, `e_sin_asistencia`, `e_nino_retirado`, `e_mes_fuera_rango`, `e_valor_invalido`, `e_fin_de_semana`, `e_sin_proceso` + `RAISE_APPLICATION_ERROR` |
| Procedimientos con / sin parámetros | `sp_registrar_asistencia(...)`, `pkg_jardin.sp_registrar_pago(...)`, `pkg_jardin.sp_generar_resumen(...)` / `sp_actualizar_morosos` |
| Funciones con / sin parámetros, usadas en SQL | `fn_edad_meses(...)`, `pkg_jardin.fn_pct_asistencia(...)`, `fn_meses_adeudados(...)`, `fn_dias_habiles(...)` / `fn_total_ninos_activos` |
| Package público y privado | Spec: funciones y procedimientos públicos. Body: tipos, constantes de negocio, `sp_log_error` (transacción autónoma), `fn_descuento_hermano`, `fn_cargar_pagos` |
| Trigger de fila | `trg_nino_valida_cupo`, `trg_nino_cupos_auditoria`, `trg_pago_valida` |
| Trigger de sentencia | `trg_pago_no_eliminar`, `trg_asistencia_log`, `trg_pago_log` |
| Reutilizable por otras aplicaciones | La app Spring Boot y la API REST solo **llaman** al PL/SQL (`JardinOracleRepository`) |
| Modelo NoSQL + CRUD | `fichas_ninos.js` (mongosh) y `FichaService` / `FichaApiController` (app) |

## 6. Resultado esperado del proceso de noviembre 2026

Hay 21 días hábiles. Casos que se deben ver en la pantalla **Proceso mensual** (o en `06_pruebas.sql`):

| Niño | Caso | Resultado |
|---|---|---|
| Julieta Alvarado | No paga desde julio | 4 meses adeudados, deuda $760.000, recargo $60.800, total **$1.010.800**, MOROSO |
| Vicente Montiel | No paga desde septiembre | 2 meses adeudados, total **$523.600** |
| Florencia Low / Lucas Vargas | Faltan mucho | 9/21 días (42,86%), ASISTENCIA BAJA |
| Renata Haro | Sin asistencia en noviembre | SIN REGISTRO DE ASISTENCIA + fila en ERROR_PROCESO |
| Martina, Lucas, Sofía, Mateo, Renata, Joaquín | Tienen un hermano matriculado antes | Descuento de $17.000 |

## 7. Guion de demostración (defensa)

1. **Inicio:** muestra la ocupación por nivel. Sala Cuna Menor está llena (4/4).
2. **Niños:** intentar matricular un niño en Sala Cuna Menor. El trigger de fila lo rechaza (ORA-20001) y la app muestra el mensaje. Retirar un niño libera el cupo y queda registrado en **Auditoría**.
3. **Proceso mensual:** ejecutar 11/2026 para mostrar el package con sus loops anidados. Luego presionar *Actualizar morosos* para que Julieta pase a MOROSO.
4. **Pagos:** pagar un mes ya pagado da DUP_VAL_ON_INDEX (-20020), y pagar con monto 0 lo rechaza el trigger (-20030).
5. **Asistencia:** registrar un sábado da una excepción de usuario (-20041).
6. **Fichas:** crear, ver, buscar por alergia, editar, agregar una observación (`$push`) y eliminar. Esto cubre el CRUD de MongoDB.
7. **API REST:** ejecutar `api-pruebas.http` para mostrar que el mismo PL/SQL se reutiliza desde otro cliente.

## 8. Limitaciones y mejoras futuras

- Los días hábiles no descuentan los feriados chilenos. Se podría agregar una tabla `FERIADO`.
- Los usuarios del login están en memoria (Spring Security). Se podrían guardar en una tabla `USUARIO` de Oracle con contraseñas BCrypt.
- El proceso mensual podría ejecutarse automáticamente con `DBMS_SCHEDULER`.
- Con más volumen de datos, el proceso podría usar `BULK COLLECT` y `FORALL`.
