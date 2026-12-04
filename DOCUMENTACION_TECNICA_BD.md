# Documentación técnica de la base de datos de SAReducción

**Versión:** 1.0  
**Fecha de revisión:** 3 de diciembre de 2026  
**Motor:** Oracle Database XE 21c  
**PDB:** `XEPDB1`  
**Esquema de aplicación:** `SA_REDUCCION`

## 1. Propósito y alcance

Este documento explica cómo se aprovisiona y valida la base de datos de SAReducción, cómo se separan las cuentas y sus privilegios, y cómo se ejecutan las reglas de negocio mediante PL/SQL. Incluye evidencia de catálogo obtenida del entorno local y una guía de pruebas reproducible.

Para evitar duplicar información, el inventario de tablas, atributos, relaciones y reglas detalladas se mantiene en [BASE_DE_DATOS.md](BASE_DE_DATOS.md). La arquitectura de la aplicación está en [ARQUITECTURA.md](ARQUITECTURA.md); las pruebas generales, en [PRUEBAS.md](PRUEBAS.md). Los scripts de [docker/init-db/](docker/init-db/) son la fuente de verdad de instalación.

No se incluyen contraseñas, datos personales ni el contenido de los datos de desarrollo. `SAR_LOAD_DEV_SEED` se menciona únicamente como selector opcional de la inicialización.

## 2. Arquitectura y flujo de acceso

Oracle se ejecuta en el contenedor `oracle-db`. El backend se conecta a `XEPDB1` con la cuenta técnica `SAR_BACKEND`; no se conecta con el propietario del esquema. Las páginas web no acceden directamente a Oracle.

```mermaid
flowchart LR
    subgraph Provisionamiento
        A[Oracle XE / XEPDB1] --> B[init-db.sh]
        B --> C[SYS: esquema, roles y cuentas]
        B --> D[SA_REDUCCION: tablas, restricciones y paquetes]
        D --> E[Validaciones de instalación]
    end
    subgraph Operación
        F[Backend Spring Boot] -->|JDBC| G[SAR_BACKEND]
        G -->|EXECUTE únicamente| H[Paquetes públicos AUTHID DEFINER]
        H --> I[PKG_SOLICITUDES_CORE interno]
        I --> J[(Tablas de SA_REDUCCION)]
        H --> K[Historiales y reglas Oracle]
    end
```

El backend autentica al usuario y decide su rol. Los paquetes reciben la identidad ya resuelta por el backend y vuelven a validar las reglas de dominio; los roles Oracle de perfiles simulados no sustituyen la autenticación de la aplicación.

## 3. Ciclo de inicialización

`docker/init-db/init-db.sh` coordina SQL*Plus, selecciona el contenedor `XEPDB1`, entrega variables de instalación y ejecuta cada script con el usuario propietario adecuado. El orden normal es:

| Orden | Script | Ejecutado como | Responsabilidad |
| --- | --- | --- | --- |
| 1 | `01-configurar-esquema.sql` | `SYSDBA` | Crea o configura `SA_REDUCCION`, sus privilegios de propietario y el directorio lógico de respaldos. |
| 2 | `02-crear-estructura.sql` | `SA_REDUCCION` | Crea tablas, constraints, índices, secuencias, triggers y catálogos base. |
| 3 | `03-crear-identidades-roles.sql` | `SYSDBA` | Crea roles de acceso y cuentas base de prueba si aún no existen. |
| 4 | `04-crear-cuenta-tecnica.sql` | `SYSDBA` | Crea o verifica `SAR_BACKEND` y comprueba que no tenga privilegios inesperados. |
| 5 | `05-crear-paquetes-permisos.sql` | `SA_REDUCCION` | Compila los paquetes de solicitudes y concede `EXECUTE` a las interfaces autorizadas. |
| 6 | `05-auditoria-seguridad.sql` | `SA_REDUCCION` | Crea la bitácora de accesos, `PKG_SEGURIDAD` y la tarea programada de depuración. |
| Opcional | `06-seed-desarrollo.sql` y `07-crear-usuarios-prueba-seed.sql` | Según orquestador | Se ejecutan solo si `SAR_LOAD_DEV_SEED` está habilitado. Este documento no describe sus filas. |

La inicialización está diseñada para un volumen Oracle vacío. Los scripts de esquema no son una migración incremental y el DDL de Oracle confirma implícitamente; un fallo a mitad de camino puede dejar objetos creados. El orquestador detiene el arranque ante errores y crea el marcador de inicialización solo después de completar las comprobaciones. No se debe usar `docker compose down -v` para actualizar una base que contiene datos.

## 4. Cuentas y privilegios

| Identidad | Función | Acceso relevante |
| --- | --- | --- |
| `SYS` | Aprovisionamiento de la PDB, cuentas, roles y objetos de instancia. | Se usa durante la inicialización; no es la conexión normal de la aplicación. |
| `SA_REDUCCION` | Propietario del esquema y de los paquetes. | Crea los objetos y tiene los privilegios de propietario requeridos por los scripts. |
| `SAR_BACKEND` | Cuenta de conexión JDBC del backend. | `CREATE SESSION` y `EXECUTE` sobre cinco paquetes públicos; sin roles ni DML directo sobre tablas. |
| `ROL_SAR_ESTUDIANTE_SIM`, `ROL_SAR_ADMIN_SIM` | Roles de cuentas Oracle de prueba. | Solo `CREATE SESSION`; no reciben permisos sobre tablas ni paquetes. |

`01-configurar-esquema.sql` crea `SAR_BACKUP_DIR` a nivel de instancia y concede `READ`/`WRITE` a `SA_REDUCCION`. Los valores de contraseñas se proporcionan mediante variables de entorno; no se registran en esta guía ni en evidencias.

La cuenta técnica no es una identidad de persona: la aplicación pasa al paquete la identidad autenticada y Oracle valida que exista en el perfil correspondiente. Para conocer las firmas y operaciones por perfil, consultar la sección de paquetes de [BASE_DE_DATOS.md](BASE_DE_DATOS.md).

## 5. Integridad y objetos del esquema

El esquema contiene **23 tablas de negocio** creadas por `02-crear-estructura.sql`; `05-auditoria-seguridad.sql` añade `SEG_AUDITORIA_ACCESOS`, para un total de **24 tablas** en la instalación actual. El conteo se confirma en el bloque de verificación de `init-db.sh` y en la evidencia de la sección 9.

Las tablas se organizan por dominios: catálogos y perfiles; convocatorias y montos; formularios, preguntas y opciones; solicitudes y respuestas; deducciones e historiales; auditoría de seguridad. Las reglas se implementan en varias capas de Oracle:

- PK, FK, UK y CHECK protegen unicidad, pertenencia y rangos de valores.
- Secuencias y triggers asignan identificadores y validan transiciones o consistencia de respuestas.
- Los paquetes registran historiales junto con las operaciones que modifican el negocio.
- Los triggers de inmutabilidad impiden modificar los historiales protegidos.

Para los atributos, nombres de constraints, relaciones y diagrama entidad-relación vigente, consultar [BASE_DE_DATOS.md](BASE_DE_DATOS.md). El archivo [DataBase.png](DataBase.png) es una referencia visual anterior y no se presenta aquí como evidencia vigente: no muestra todos los objetos actuales, incluida la bitácora de auditoría.

## 6. Paquetes y transacciones

Los paquetes del esquema se declaran con `AUTHID DEFINER`. `SAR_BACKEND` recibe `EXECUTE` solo sobre las cinco interfaces públicas; `PKG_SOLICITUDES_CORE` es interno y no se concede a la cuenta técnica.

| Paquete | Alcance técnico |
| --- | --- |
| `PKG_SOLICITUDES_CORE` | Validaciones compartidas, registro de historiales y operaciones comunes de solicitudes. |
| `PKG_ESTUDIANTE` | Operaciones de solicitudes y consultas asociadas a estudiantes. |
| `PKG_ASPIRANTE` | Validación de identidad y operaciones asociadas a aspirantes. |
| `PKG_ADMINISTRADOR` | Consultas administrativas, decisiones, deducciones y gestión de convocatorias. |
| `PKG_FORMULARIO` | Consulta del formulario y operaciones de respuestas. |
| `PKG_SEGURIDAD` | Registro de eventos de seguridad y consulta controlada de datos para autenticación. |

En las operaciones de negocio, los paquetes usan savepoints y revierten sus cambios ante errores; el cliente Java controla el `COMMIT` o `ROLLBACK` de la transacción JDBC. La auditoría es una excepción deliberada: `PKG_SEGURIDAD.registrar_evento` usa una transacción autónoma para conservar el evento de seguridad aunque la operación de negocio falle.

## 7. Auditoría y retención

`SEG_AUDITORIA_ACCESOS` guarda eventos técnicos de acceso y sesión asociados a un identificador de correlación. La cuenta `SAR_BACKEND` inserta a través de `PKG_SEGURIDAD`, no recibe acceso directo a la tabla y la bitácora excluye contraseñas, CURP y correos.

`PRC_SEG_DEPURAR_AUDITORIA` elimina registros que superan la retención indicada (mínimo 30 días). `JOB_SEG_DEPURAR_AUDITORIA` queda programado diariamente a las 03:00 con una retención de 365 días. Su existencia y estado habilitado se comprueban al inicializar.

## 8. Casos de verificación

Los siguientes casos están cubiertos por los scripts existentes. La columna de resultado describe lo que comprueba el script; no afirma que todas las suites se hayan ejecutado durante la preparación de este documento.

| Caso | Qué comprueba | Evidencia automatizada |
| --- | --- | --- |
| Inicialización del esquema | 24 tablas, 10 objetos de especificación/cuerpo de los cinco paquetes públicos válidos, cuentas y roles esperados, cinco grants `EXECUTE`, privilegios mínimos y job habilitado. | Bloque final de [init-db.sh](docker/init-db/init-db.sh). |
| Ciclo de solicitud | Alta con historial inicial, unicidad, campos obligatorios, retiro y reenvío conservando el identificador. | [reglas-negocio-test.sql](docker/init-db/pruebas/reglas-negocio-test.sql), casos 1-6. |
| Decisiones administrativas | Rechazo exige comentario; autorización, cancelación, reautorización y aplicación conservan reglas de estado y montos. | [reglas-negocio-test.sql](docker/init-db/pruebas/reglas-negocio-test.sql), casos 7-10. |
| Integridad e historiales | No se modifican historiales protegidos; se rechazan fechas inválidas, traslapes y eliminación de convocatorias con solicitudes. | [reglas-negocio-test.sql](docker/init-db/pruebas/reglas-negocio-test.sql), casos 11-13. |
| Auditoría de seguridad | Transacción autónoma, normalización, límites de longitud, rechazo de eventos inválidos, retención mínima y job habilitado. | [07-auditoria-seguridad-test.sql](docker/init-db/pruebas/07-auditoria-seguridad-test.sql). |

El script de reglas de negocio requiere el esquema y catálogos preparados. Sus pruebas crean registros temporales y terminan con `ROLLBACK`; aun así, se recomienda ejecutarlas en un entorno de pruebas. El helper [aplicar-05-auditoria.sh](docker/init-db/aplicar-05-auditoria.sh) vuelve a aplicar el DDL de auditoría y, con `--probar`, ejecuta su prueba; úsese solo en un entorno donde esté autorizado actualizar ese objeto.

## 9. Evidencia del entorno local

**Captura de catálogo obtenida el 3 de diciembre de 2026** en el contenedor Oracle local (`XEPDB1`). La consulta se ejecutó como `SYSDBA` contra vistas `DBA_*`; no leyó filas de negocio ni modificó objetos.

```text
CHECK_NAME                 RESULT
---------------------- ----------
TABLES                         24
INVALID_OBJECTS                 0
PUBLIC_PACKAGES_VALID          10
BACKEND_EXECUTE_GRANTS          5
ENABLED_AUDIT_JOBS              1
```

La consulta se puede reproducir de forma de solo lectura:

```sql
ALTER SESSION SET CONTAINER = XEPDB1;

SELECT COUNT(*) AS tablas
  FROM DBA_TABLES
 WHERE OWNER = 'SA_REDUCCION';

SELECT COUNT(*) AS objetos_invalidos
  FROM DBA_OBJECTS
 WHERE OWNER = 'SA_REDUCCION'
   AND STATUS <> 'VALID';

SELECT COUNT(*) AS paquetes_publicos_validos
  FROM DBA_OBJECTS
 WHERE OWNER = 'SA_REDUCCION'
   AND OBJECT_NAME IN ('PKG_ESTUDIANTE', 'PKG_ADMINISTRADOR', 'PKG_ASPIRANTE',
                       'PKG_SEGURIDAD', 'PKG_FORMULARIO')
   AND OBJECT_TYPE IN ('PACKAGE', 'PACKAGE BODY')
   AND STATUS = 'VALID';

SELECT COUNT(*) AS grants_execute_backend
  FROM DBA_TAB_PRIVS
 WHERE GRANTEE = 'SAR_BACKEND'
   AND OWNER = 'SA_REDUCCION'
   AND TABLE_NAME IN ('PKG_ESTUDIANTE', 'PKG_ADMINISTRADOR', 'PKG_ASPIRANTE',
                      'PKG_SEGURIDAD', 'PKG_FORMULARIO')
   AND PRIVILEGE = 'EXECUTE';

SELECT COUNT(*) AS jobs_auditoria_habilitados
  FROM DBA_SCHEDULER_JOBS
 WHERE OWNER = 'SA_REDUCCION'
   AND JOB_NAME = 'JOB_SEG_DEPURAR_AUDITORIA'
   AND ENABLED = 'TRUE';
```

### Evidencia visual pendiente

En el repositorio no se encontraron capturas de las pruebas SQL ni de la salida de inicialización. La evidencia disponible en esta versión es el resultado de catálogo anterior y el diagrama Mermaid de arquitectura. Cuando se obtengan capturas reales, guardarlas en `documentacion/evidencia-bd/` con nombres descriptivos (por ejemplo, `01-inicializacion.png`, `02-privilegios.png`, `03-pruebas-reglas.png`) e insertarlas aquí con su fecha, entorno y caso asociado. Antes de anexarlas, ocultar contraseñas, correos, CURP, identificadores personales y tokens.

## 10. Operación y referencias

- La inicialización automática se ejecuta al crear el volumen de Oracle por primera vez; editar un SQL no actualiza por sí solo un esquema que ya está en uso.
- No ejecutar `docker compose down -v` para aplicar cambios: elimina el volumen de datos.
- La estrategia de respaldo y restauración con Data Pump está documentada en [BASE_DE_DATOS.md](BASE_DE_DATOS.md).
- La inicialización, los permisos y las reglas permanecen definidos en [docker/init-db/](docker/init-db/); esta guía no sustituye esos scripts.
