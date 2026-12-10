# TP Grupal OO2 2026 - Sistema de Gestión "Epicentro Gourmet"

Trabajo práctico grupal de Orientación a Objetos II (UNLa) · **Grupo 10**.

Aplicación web para gestionar los festivales del predio Epicentro Gourmet: unidades de venta, personal, pedidos, canon, sueldos y rentabilidad. Tiene tres zonas según el rol del usuario: **Administrador**, **Responsable** de una unidad de venta y **Empleado**.

- **Hito 1 (Hibernate):** repositorio aparte, [TPGrupalOO2Grupo10](https://github.com/JuanAvalle77/TPGrupalOO2Grupo10) (tag `hito1`, tal cual se entregó).
- **Hito 2 (Spring Boot):** este repositorio (proyecto Maven en la raíz).

## Índice

1. [Grupo](#grupo)
2. [Stack](#stack)
3. [Cómo correr la aplicación](#cómo-correr-la-aplicación)
4. [Qué se puede probar hoy](#qué-se-puede-probar-hoy)
5. [Estructura del proyecto](#estructura-del-proyecto)
6. [Diagrama de clases](#diagrama-de-clases)
7. [Casos de uso implementados y responsables](#casos-de-uso-implementados-y-responsables)
8. [Cómo trabajar (ramas y Pull Requests)](#cómo-trabajar-ramas-y-pull-requests)
9. [Hito 3: API REST con Swagger](#hito-3-api-rest-con-swagger)

## Grupo

**Grupo 10**

| Nombre y Apellido | Usuario GitHub |
|---|---|
| Juan Ignacio Avalle | JuanAvalle77 |
| Santiago Agarzúa | SantiagoCode06 |
| Franco Joaquín Luzardo | FJLuzardo (se dio de baja del trabajo antes de la entrega del Hito 2) |
| Federico Acosta Rosales | FederAcosta |

## Stack

Java 17+ · Spring Boot 3.3 (Web, Data JPA, Security, Validation, Mail) · Thymeleaf · Maven · MySQL 8 · Lombok · ModelMapper · OpenPDF

## Cómo correr la aplicación

### 1) Clonar el repositorio
```bash
git clone https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10.git
cd TPGrupalOO2Hito2Grupo10
```
(Tienen que haber aceptado la invitación como colaboradores.)

### 2) Requisitos
- **JDK 17 o superior** (sirve el JDK 21 que trae Eclipse).
- **MySQL 8** corriendo.
- No hace falta instalar Maven: el proyecto trae el wrapper (`mvnw`).

### 3) Crear la base de datos
```sql
CREATE DATABASE epicentro_gourmet_h2 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 4) Variables de entorno
Las credenciales **no** se escriben en el código: `application.yml` las lee del entorno.

| Variable | Obligatoria | Descripción |
|---|---|---|
| `DB_USERNAME` | sí | usuario de MySQL (ej: `root`) |
| `DB_PASSWORD` | sí | contraseña de MySQL |
| `DB_URL` | no | por defecto `jdbc:mysql://localhost:3306/epicentro_gourmet_h2?serverTimezone=America/Argentina/Buenos_Aires` |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | no | cuenta SMTP para enviar mails (ver [Envío de mails](#envío-de-mails)). Si no se definen, el mail se muestra en la consola. |
| `JAVA_HOME` | si Java no está en el PATH | carpeta del JDK (ver [Problemas frecuentes](#problemas-frecuentes)) |

> No usar el nombre `USERNAME`: en Windows ya existe y es el usuario del sistema.

PowerShell, para la sesión actual (las variables valen solo para esa ventana, así que la app se levanta desde la misma):
```powershell
$env:DB_USERNAME="root"; $env:DB_PASSWORD="tu_password"
```
En Eclipse/STS: *Run Configurations → Environment*. En IntelliJ: *Edit Configurations → Environment variables*. En VS Code, la terminal integrada es una PowerShell común.

### 5) Primera ejecución (crea las tablas)
```bash
./mvnw spring-boot:run          # en Windows PowerShell: .\mvnw spring-boot:run
```
La primera vez baja Maven y las librerías, y puede tardar unos minutos. Cuando aparezca `Started EpicentrogourmetApplication`, detener la app con `Ctrl+C`.

### 6) Cargar los datos de prueba
Por consola:
```bash
mysql -u root -p --default-character-set=utf8mb4 epicentro_gourmet_h2 < sql/datos_prueba.sql
```
(En PowerShell el `<` no funciona: usar `cmd /c "mysql ... < sql\datos_prueba.sql"` o MySQL Workbench.)

Con **MySQL Workbench**: *File → Open...* y elegir `sql/datos_prueba.sql`; agregar como **primera línea** `USE epicentro_gourmet_h2;`, seleccionar todo (`Ctrl+A`) y tocar **Run**.

El script se puede volver a ejecutar cuando quieran: borra los datos y los recarga (sirve para dejar todo limpio antes de una demo). Las fechas son relativas a hoy, así que siempre hay un festival activo.

### 7) Usar la aplicación
Volver a correr `./mvnw spring-boot:run` y entrar a http://localhost:8080

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `admin123` | Administrador |
| `juan.perez@epicentro.com` | `resp123` | Responsable de *El Fueguito* (festival activo) |
| `rocio.fernandez@epicentro.com` | `resp123` | Responsable de *La Empanada Andante* |
| `pedro.gomez@epicentro.com` | `resp123` | Responsable de *La Carpa de Pedro* |
| `lucia.gomez@epicentro.com` | `emp123` | Empleada (cajera) |
| `marcos.diaz@epicentro.com` | `emp123` | Empleado (cocina) |
| `valentina.ortiz@epicentro.com` | `emp123` | Empleada (lavaplatos, trabajó en 2 festivales) |

Para correr los tests: `./mvnw test`.

### Envío de mails
Cuando el responsable da de alta a un empleado, el sistema le manda un mail con su usuario (su email) y una contraseña generada al azar.

- **Sin configurar:** si no se definen `MAIL_USERNAME` y `MAIL_PASSWORD`, la app funciona igual y el mensaje completo (con usuario y contraseña) queda escrito en la consola. Sirve para desarrollar.
- **Con mail real (Gmail):**
  1. En la cuenta de Google, activar la **Verificación en 2 pasos** (Seguridad).
  2. Crear una **contraseña de aplicación** (Seguridad → Contraseñas de aplicaciones). Son 16 letras, y se usan **sin espacios**.
  3. Definir las variables antes de levantar la app (en la misma terminal):
     ```powershell
     $env:MAIL_USERNAME="tu_cuenta@gmail.com"; $env:MAIL_PASSWORD="LAS16LETRASSINESPACIOS"
     ```
- **Si el envío falla** (clave incorrecta, sin internet), el alta se deshace entera y la pantalla avisa *"No se pudo enviar el mail"*: no queda un empleado sin poder entrar.
- **Seguridad:** la contraseña de aplicación nunca va en el código ni en el repositorio. Si se filtra, se revoca desde la misma página de Google.

### Problemas frecuentes

| Qué pasa | Qué hacer |
|---|---|
| `JAVA_HOME not found` | Apuntarla al JDK. Para encontrarlo: `Get-ChildItem "C:\Program Files\Java","C:\Program Files\Eclipse Adoptium","$env:USERPROFILE\.p2" -Filter javac.exe -Recurse -ErrorAction SilentlyContinue \| Select-Object -First 5 FullName`. `JAVA_HOME` es esa ruta **sin** `\bin\javac.exe`. Ej: `$env:JAVA_HOME="C:\Users\tu_usuario\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.8.v20250724-1412\jre"` |
| `Access denied for user 'root'` | `DB_USERNAME` o `DB_PASSWORD` incorrectos. |
| `Unknown database 'epicentro_gourmet_h2'` | Falta el paso 3: crear la base. |
| La página de inicio no muestra festivales o no hay usuarios | Faltan los datos de prueba (paso 6). |
| `Port 8080 was already in use` | Hay otra copia de la app corriendo: cerrar esa terminal. |
| `mysql` no se reconoce como comando | Usar MySQL Workbench, o la ruta completa (`C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe`). |
| El alta de empleado dice *"No se pudo enviar el mail"* | Revisar `MAIL_USERNAME`/`MAIL_PASSWORD` (16 letras sin espacios, misma cuenta donde se generaron). |
| Errores de `getX()/setX()` inexistentes en el IDE | Instalar Lombok en el IDE (`java -jar lombok.jar`, está en `~/.m2/repository/org/projectlombok/lombok/`), o correr siempre con `mvnw` desde la terminal. |

## Qué se puede probar hoy

| Zona | Rutas | Qué hace |
|---|---|---|
| Público | `/` · `/login` | Inicio con los festivales (en curso, próximo y finalizado) · inicio de sesión |
| Responsable | `/responsable` | Panel con una tarjeta por caso de uso |
| | `/responsable/canon` | Canon que paga la unidad, con el detalle del cálculo |
| | `/responsable/haberes` | Liquidación de sueldos del personal de la unidad |
| | `/responsable/empleados` | Lista y filtros de empleados activos · alta (`/nuevo`), modificación (`/{id}/editar`), baja lógica y reactivación |
| | `/responsable/platos` | Menú y alta de platos de la unidad |
| | `/responsable/reporte-recaudacion` | Recaudación de un festival |
| | `/responsable/rentabilidad` | Rentabilidad neta de los días transcurridos del festival o de un rango de fechas; sueldos y canon se imputan en proporción a los días, con el resultado de cada día y si fue rentable |
| | `/responsable/plato-estrella` | Plato más vendido de una unidad |
| Empleado | `/empleado` | Panel del empleado |
| | `/empleado/mi-informacion` | Festivales y unidades asignados al empleado |
| | `/empleado/hoy` | En qué unidad y festival activo trabaja hoy |
| | `/empleado/sueldos` | Sus liquidaciones por festival y descarga del recibo en PDF (`/empleado/sueldos/{festivalId}/recibo`) |
| | `/empleado/cerrar-caja` | Cierre diario de caja (solo cajeros) |
| Administrador | `/admin` · `/admin/festivales` · `/admin/ranking` · `/admin/mayor-canon` | Panel, festivales y unidades, ranking por recaudación y unidades con mayor canon |
| Público | `/registro` | Registro de una unidad y su responsable con cuenta de acceso |

La seguridad separa tres zonas: `/admin/**` (ADMIN), `/responsable/**` (RESPONSABLE) y `/empleado/**` (EMPLEADO); entrar a la zona de otro rol da **403**. Las contraseñas se guardan con BCrypt, los formularios llevan token CSRF y el login redirige al panel del rol.

## Estructura del proyecto

```
src/main/java/com/unla/epicentrogourmet/
  entities/       entidades JPA (modelo del diagrama)
  enums/          Rol, RolCocina, Turno, TipoEmpleado
  repositories/   interfaces JpaRepository
  services/       interfaz + implementation/ (lógica de negocio)
  controllers/    controladores MVC (devuelven vistas Thymeleaf)
  dtos/           DTOs de reportes y formularios (no persisten)
  exceptions/     ReglaDeNegocioException (validaciones de carga)
  helpers/        ViewRouteHelper, ContraseniaAleatoria, EtiquetasHelper
  configuration/  seguridad, ModelMapper
src/main/resources/templates/   vistas (layout.html con navbar por rol)
src/test/                       tests de servicios y controladores
sql/datos_prueba.sql            datos de prueba
diagrama/                       diagramas de clases
docs/GUIA_CASOS_DE_USO.md       guía de cada caso de uso
```

## Diagrama de clases

**[Ver el diagrama de clases del Hito 2](diagrama/diagrama-clases-hito2.md)** (se dibuja directo en GitHub, con la lista de cambios respecto al Hito 1). El del Hito 1 sigue en [`diagrama/oo2UML.dia`](diagrama/oo2UML.dia) (fuente editable).

## Casos de uso implementados y responsables

Guía detallada de cada caso de uso (rutas, reglas y cómo verificarlo): [`docs/GUIA_CASOS_DE_USO.md`](docs/GUIA_CASOS_DE_USO.md).

**Estado final:** los **16 casos de uso** del enunciado están implementados en `main`: 9 a nombre de cada integrante y 7 como proyecto base.

| Integrante | Casos de uso | Cantidad |
|---|---|---|
| Juan Avalle | ABM de empleados + mail · Canon · Haberes | 3 |
| Federico Acosta | Recibo de sueldo en PDF · Dónde trabajo hoy · Cerrar caja | 3 |
| Santiago Agarzúa | Registro de unidad · Alta de platos · Plato estrella | 3 |
| Franco Luzardo | se dio de baja del trabajo antes de la entrega | 0 |
| **Proyecto base** (se defiende en conjunto) | Filtros · Mayor canon · Ver festivales y unidades · Ranking · Reporte de recaudación · Rentabilidad neta · Ver mi información | 7 |

| # | Caso de uso | Rol | Responsable | Rama | Dónde está el trabajo |
|---|---|---|---|---|---|
| Base | Proyecto Maven, entidades, login por roles, inicio con festivales, script SQL | todos | Juan Avalle | `CUBaseProyectoJuanAvalle` | [PR #1 (repo del Hito 1)](https://github.com/JuanAvalle77/TPGrupalOO2Grupo10/pull/1) |
| 1 | Ver festivales y unidades de venta de un festival | Admin | Proyecto base | - | commit directo [`8647efa`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/8647efa1cd50d3aca4bf7ce187eb7ca51d7dcac9) |
| 2 | Ranking de unidades por recaudación | Admin | Proyecto base | - | commit directo [`8647efa`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/8647efa1cd50d3aca4bf7ce187eb7ca51d7dcac9) |
| 3 | Unidades con mayor canon (`ReporteMayoresCanonDTO`) | Admin | Proyecto base | - | commit directo [`8647efa`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/8647efa1cd50d3aca4bf7ce187eb7ca51d7dcac9) |
| 4 | Registro de Unidad de Venta con su Responsable (crea usuario) | Público | Santiago Agarzúa | `CURegistroUnidadSantiagoAgarzua` | [PR #7](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/7) (abierto, sin mergear) |
| 5 | Alta, baja lógica, modificación y reactivación de empleados + **mail** | Responsable | Juan Avalle | `CUABMEmpleadosJuanAvalle` | [PR #3](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/3) |
| 6 | Filtros de empleados por uno o varios atributos (solo activos) | Responsable | Proyecto base | - | commit directo [`8647efa`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/8647efa1cd50d3aca4bf7ce187eb7ca51d7dcac9) |
| 7 | Alta de platos | Responsable | Santiago Agarzúa | `CUAltaPlatosSantiagoAgarzua` | [PR #8](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/8) (abierto, sin mergear) |
| 8 | Cálculo de canon de una unidad | Responsable | Juan Avalle | `CUCalculoCanonJuanAvalle` | [PR #1](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/1) |
| 9 | Liquidación de haberes | Responsable | Juan Avalle | `CULiquidacionHaberesJuanAvalle` | [PR #2](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/2) |
| 10 | Reporte de recaudación de un festival (`ReporteVentaDTO`) | Responsable | Proyecto base | - | commit directo [`8647efa`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/8647efa1cd50d3aca4bf7ce187eb7ca51d7dcac9) |
| 11 | Rentabilidad neta de una unidad, día por día (y entre dos fechas) | Responsable | Proyecto base | - | commit directo [`8647efa`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/8647efa1cd50d3aca4bf7ce187eb7ca51d7dcac9), corregida en [`1a46b10`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/1a46b101cc99b9574e9b535562f15ef014fd3b25) y [`32a0572`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/32a0572021a1a9aa294914106ac7ade728f4d2c0) |
| 12 | Plato estrella (`PlatoDTO`) | Responsable | Santiago Agarzúa | `CUPlatoEstrellaSantiagoAgarzua` | [PR #9](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/9) (abierto, sin mergear) |
| 13 | Ver mi información (festivales y unidades en las que trabajé) | Empleado | Proyecto base | - | commit directo [`8647efa`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/8647efa1cd50d3aca4bf7ce187eb7ca51d7dcac9) |
| 14 | Recibo de sueldo en **PDF** | Empleado | Federico Acosta | `CUReciboSueldoFedericoAcosta` | [PR #6](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/6) |
| 15 | Ver en qué festival activo y unidad trabajo hoy | Empleado | Federico Acosta | `CUDondeTrabajoHoyFedericoAcosta` | [PR #5](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/5) |
| 16 | Cerrar caja (cajero) | Empleado | Federico Acosta | `CUCerrarCajaFedericoAcosta` | [PR #4](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/4) |

### Cómo se llegó a este reparto
- Cada integrante tiene **3 casos de uso** a su nombre, con su Pull Request: Juan (#1, #2 y #3), Federico (#4, #5 y #6) y Santiago (#7, #8 y #9).
- **Franco Luzardo** se dio de baja del trabajo antes de la entrega del Hito 2. Sus casos de uso (1, 2, 10 y 13) pasaron al proyecto base.
- Los otros **7 casos de uso** (1, 2, 3, 6, 10, 11 y 13) forman el **proyecto base** y se defienden en conjunto. Se incorporaron a `main` en un **commit directo** de Juan ([`8647efa`](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/commit/8647efa1cd50d3aca4bf7ce187eb7ca51d7dcac9)).
- **Santiago Agarzúa** entregó los casos 4, 7 y 12 como Pull Requests (#7, #8 y #9) cuando el proyecto ya estaba completo en `main`. Ese mismo commit directo incluía una implementación de esos tres casos, así que se decidió **no mergear** los PRs para no reemplazar código ni adaptar el resto de las partes. Quedan **abiertos** como registro de su trabajo y esos casos de uso figuran a su nombre.
- La **rentabilidad neta** (caso 11) se corrigió después del feedback de la defensa: los sueldos y el canon se imputan en proporción a los días evaluados y se calcula si cada día fue rentable. Esos cambios también se subieron directo a `main`.

### Requisitos del enunciado

**Mínimos por grupo:** 1 envío de mail (CU 5) · 1 DTO de reporte (CU 3, `ReporteMayoresCanonDTO`; también los CU 10 y 12) · 1 PDF (CU 14).

**Validaciones de carga (2 por integrante):**

| Integrante | Validaciones | Dónde |
|---|---|---|
| Juan Avalle | personal mayor de edad · email con formato válido y único | CU 5 |
| Federico Acosta | un pedido solo puede cargarse con la fecha del día y cantidades mayores a 0 · un único cierre de caja por cajero y por día | CU 16 |
| Santiago Agarzúa | código de unidad único y con formato válido · precio de venta mayor al costo de producción del plato | CU 4 y CU 7 |

## Cómo trabajar (ramas y Pull Requests)

Cada caso de uso entra a `main` **mediante Pull Request**. No se pushea directo a `main`.

### 1) Crear la rama y desarrollar
```bash
git checkout main && git pull
git checkout -b CUAltaPlatosSantiagoAgarzua      # CU<Funcionalidad><Nombre>
# ... desarrollar y probar el caso de uso ...
git add .
git commit -m "CU Alta de platos: entidad, repositorio, servicio, controlador y vista"
git push -u origin CUAltaPlatosSantiagoAgarzua
```

### 2) Abrir el Pull Request
- **Desde la web (lo más simple):** después del `push`, entrar al repo en GitHub: aparece un cartel amarillo **"Compare & pull request"**. Si no aparece, pestaña *Pull requests* → *New pull request* → base `main`, compare tu rama.
- **Desde la terminal** (solo si tienen instalado y logueado GitHub CLI): `gh pr create --base main --fill`

En la descripción del PR completar:
1. **Qué hace** el caso de uso (una o dos líneas).
2. **Qué se hizo:** entidades/consultas, repositorios, servicios, controladores, vistas.
3. **Cómo probarlo:** qué usuario usar (ver tabla de usuarios) y qué debería verse.

### 3) Si `main` cambia mientras trabajás
Cuando se mergean otros PRs, tu rama queda atrasada. Antes de pedir la revisión (o si GitHub avisa de conflictos):
```bash
git fetch origin
git merge origin/main        # resolver conflictos si los hay, probar, y:
git push
```
Si hay conflicto en un archivo compartido (`layout.html`, el `index.html` de un panel, `ViewRouteHelper`), conservar **ambos** cambios.

### 4) Revisión y merge
- Un compañero **distinto del autor** revisa el PR (ver abajo). El autor lo mergea con **Create a merge commit** cuando está aprobado (así se conservan los commits de cada uno), y borra la rama recién cuando todo lo que dependía de ella ya se mergeó.
- **Link del PR en el README:** la tabla de casos de uso la completa **una sola persona (Juan)** para no generar conflictos. Pasale el link de tu PR por el grupo.

### Cómo revisar un Pull Request
1. **Leer los cambios:** en el PR, pestaña **Files changed**. Para comentar una línea, pasar el mouse sobre el número y tocar el **+** azul. Si el PR está apilado sobre otro (su base no es `main`), solo se ven los cambios propios.
2. **Probarlo en tu compu** (lo más importante):
   ```bash
   git fetch origin
   git checkout CUAltaPlatosSantiagoAgarzua     # la rama del PR
   ./mvnw test                                   # tests
   ./mvnw spring-boot:run                        # y probar el flujo con el usuario que indica el PR
   ```
3. **Checklist:**
   - [ ] Compila, los tests pasan y el flujo descripto funciona con los datos de prueba.
   - [ ] Sigue la estructura (entidad / repositorio / servicio / controlador / vista) y usa un controlador propio.
   - [ ] La ruta está bajo el prefijo de su rol (`/admin`, `/responsable`, `/empleado`) y otro rol recibe 403.
   - [ ] Nada hardcodeado: los valores de negocio salen de `CostoFestival`.
   - [ ] Sin contraseñas ni datos personales en el código.
   - [ ] Tiene las validaciones de carga que le tocan y mensajes de error claros.
   - [ ] Tiene su link en el navbar del rol y su tarjeta activa en el panel.
   - [ ] La descripción del PR explica qué se hizo y cómo probarlo; no toca archivos de otros casos de uso salvo su tarjeta/link.
4. **Resolver la revisión:** botón **Review changes** → *Approve* (está bien), *Request changes* (hay que corregir algo) o *Comment* (dudas). Dejá comentarios concretos ("en la línea X falta validar Y").

### Reglas generales
1. Cada caso de uso agrega su link en el `navbar` de `layout.html` (dentro del bloque de su rol) y reemplaza su tarjeta *Pendiente* en el panel del rol.
2. Nada hardcodeado: los valores de negocio (sueldo base, canon, plus) salen de `CostoFestival`.
3. Credenciales solo por variables de entorno; nunca commitear contraseñas ni claves de aplicación.
4. Si falta una entidad o un campo, avisar en el grupo antes de modificarla.
5. Si el caso de uso agrega clases o métodos, actualizar el [diagrama de clases](diagrama/diagrama-clases-hito2.md).

## Hito 3: API REST con Swagger

El Hito 3 se desarrolla en la rama `api-rest`. Los controladores REST deben ubicarse en `com.unla.epicentrogourmet.controllers.api`, separados de los controladores MVC existentes.

### Documentación y prueba interactiva

- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- Documento OpenAPI: <http://localhost:8080/v3/api-docs>
- Estas rutas están permitidas en Spring Security para consultar la documentación sin iniciar sesión.

### Requisitos por integrante

Cada integrante implementa un controlador REST con, como mínimo:

- Un endpoint `POST`.
- Un endpoint `GET` que filtre por al menos tres parámetros.
- Documentación y prueba de ambos endpoints desde Swagger UI.

### Rama y Pull Requests

1. `api-rest` es la rama de integración del Hito 3; no se desarrolla directamente sobre ella.
2. Crear una rama por aporte desde `api-rest`, por ejemplo `PedidosApiFedericoAcosta`.
3. Abrir un Pull Request desde esa rama con destino a `api-rest`.
4. Agregar en este README una sección ApiRest con cada endpoint, su responsable y el enlace al PR.
5. Revisar y probar los endpoints desde Swagger antes de integrar cada PR.

El aporte de Federico incluye estos endpoints:

| Responsable | Método y ruta | Filtros / datos | PR |
|---|---|---|---|
| Federico Acosta | `POST /api/pedidos` | Festival, unidad, fecha y platos con cantidades | [PR #11](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/11) |
| Federico Acosta | `GET /api/pedidos` | `festivalId`, `unidadId` y `fecha` (formato `yyyy-MM-dd`) | [PR #11](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/11) |
| Juan Avalle | `POST /api/empleados` | Alta de cajero o cocinero con unidad, datos personales y tipo | [PR #12](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/12) |
| Juan Avalle | `GET /api/empleados` | `unidadId`, `nombreApellido`, `dni`, `tipo` y `detalle` | [PR #12](https://github.com/JuanAvalle77/TPGrupalOO2Hito2Grupo10/pull/12) |

El `POST /api/pedidos` reutiliza la regla existente de que los pedidos se cargan con fecha de hoy y cantidades positivas. Para probar las operaciones protegidas en Swagger, iniciar sesión primero en la aplicación; la sesión autenticada se comparte con la interfaz de Swagger.

Los endpoints de pedidos aceptan responsables y empleados autenticados, y cada usuario solo puede consultar o cargar pedidos para una unidad propia o a la que esté asignado. La protección CSRF permanece activa: Swagger UI obtiene el cookie `XSRF-TOKEN` y envía su valor en el header `X-XSRF-TOKEN` al ejecutar operaciones.

El `POST /api/empleados` reutiliza las validaciones del alta existente y envía las credenciales por email. Ambos endpoints requieren iniciar sesión como Responsable; el GET solo consulta empleados activos de una unidad a cargo.

### Prueba de la API de empleados en Swagger

1. Iniciar la aplicación y autenticarse como Responsable en el sitio. Abrir después Swagger UI en la misma sesión.
2. En `GET /api/empleados`, completar `unidadId` con una unidad a cargo. Se pueden combinar los filtros `nombreApellido`, `dni`, `tipo` (`CAJERO` o `COCINA`) y `detalle` (por ejemplo, `MANANA` o `COCINERO`).
3. Para probar `POST /api/empleados`, usar una unidad propia y reemplazar el email de ejemplo por una dirección real, accesible y todavía no registrada. El alta envía las credenciales por email, por lo que también debe estar configurado el SMTP.

Ejemplo de cuerpo para el POST:

```json
{
  "unidadId": 1,
  "nombre": "Ana",
  "apellido": "Pérez",
  "dni": 12345678,
  "fechaNacimiento": "1995-03-10",
  "fechaIngreso": "2020-01-01",
  "email": "ana.prueba@example.com",
  "contacto": "11-1234-5678",
  "tipo": "CAJERO",
  "turno": "MANANA"
}
```
