# KararDefteri API

Proje bazlı toplantı, karar ve görev takibi için modül bazlı katmanlı bir REST API uygulamasıdır. Java 21, Spring Boot 4.1.1, Spring MVC, Spring Security, Spring Data JPA, PostgreSQL ve Flyway kullanılır.

## Yerelde çalıştırma

Java 21 ve çalışan bir PostgreSQL 16 veya daha yeni sürüm gereklidir. Maven Wrapper, Maven'ı ilk çalıştırmada otomatik indirir. PostgreSQL doğrudan makinede veya erişilebilir bir sunucuda çalışabilir.

Java sürümünü kontrol et:

```powershell
java -version
```

İlk kurulumda PostgreSQL yönetici hesabıyla bağlanıp veritabanlarını oluştur:

```sql
CREATE USER karardefteri WITH PASSWORD 'karardefteri_local_only';
CREATE DATABASE karardefteri OWNER karardefteri;
CREATE DATABASE karardefteri_test OWNER karardefteri;
```

Proje kökünde yerel ayarları kopyala:

**Windows PowerShell:**

```powershell
Copy-Item .env.example .env
```

**Linux / macOS:**

```sh
cp .env.example .env
```

`.env` dosyasını kendi PostgreSQL bilgilerine göre düzenle:

```properties
DB_NAME=karardefteri
DB_USERNAME=karardefteri
DB_PASSWORD=12345
DB_PORT=5432
FRONTEND_ORIGIN=
```

Gerçek PostgreSQL parolanı `DB_PASSWORD` alanına yaz. `.env` dosyası yerel ayarlar içindir ve Git'e eklenmemelidir. `.env.example` dosyasında gerçek parola bulunmamalıdır.

Desteklenen ortam değişkenleri:

| Değişken | Açıklama |
|---|---|
| `DB_NAME` | Veritabanı adı |
| `DB_USERNAME` | PostgreSQL kullanıcı adı |
| `DB_PASSWORD` | PostgreSQL parolası |
| `DB_PORT` | PostgreSQL bağlantı portu |
| `DB_URL` | İsteğe bağlı tam JDBC bağlantı adresi |
| `FRONTEND_ORIGIN` | Frontend uygulamasının izin verilen origin adresi |

Spring Boot, proje kökündeki `.env` dosyasını properties formatında okur. PostgreSQL başka bir sunucudaysa `DB_URL`, `DB_USERNAME` ve `DB_PASSWORD` değerlerini bağlantı bilgilerine göre ayarlayın.

Uygulamayı başlat:

**Windows PowerShell:**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux / macOS:**

```sh
./mvnw spring-boot:run
```

macOS'ta PostgreSQL kurulu değilse Homebrew ile kurulabilir:

```sh
brew install postgresql@17
brew services start postgresql@17
export PATH="$(brew --prefix postgresql@17)/bin:$PATH"
psql -d postgres
```

Son komut SQL oturumunu açar; yukarıdaki ilk kurulum SQL'lerini burada çalıştırabilirsiniz.

Uygulama çalıştıktan sonra:

```sh
curl http://localhost:8080/actuator/health
```

## Veritabanı ve migration

Veritabanı şeması Flyway migration dosyaları üzerinden yönetilir.

Migration dosyaları:

```text
src/main/resources/db/migration/
```

- Flyway migration'ları uygulama başlatılırken çalıştırılır.
- `V1`, `V2` ve devamındaki sürümlerin sırası korunmalıdır.
- Uygulanmış migration dosyaları değiştirilmemelidir.
- Yeni şema değişiklikleri yeni bir migration dosyasıyla eklenmelidir.
- `.sql.example` uzantılı dosyalar otomatik çalıştırılmaz.
- Hibernate `ddl-auto: validate` ile mevcut şemayı doğrular.
- Flyway temizleme işlemi `clean-disabled: true` ile kapalıdır.

Migration rehberi: [Migration README](src/main/resources/db/migration/README.md)

## Kimlik doğrulama ve CSRF

Uygulama Spring Security ile session tabanlı kimlik doğrulama kullanır.

### 1. CSRF token alma

Önce aşağıdaki endpoint'e GET isteği gönderilir:

```http
GET /api/auth/csrf
```

Örnek cevap:

```json
{
  "token": "<CSRF_TOKEN>",
  "headerName": "X-XSRF-TOKEN",
  "parameterName": "_csrf"
}
```

CSRF token cevabındaki cookie ve token bilgileri sonraki isteklerde kullanılmalıdır.

### 2. Giriş yapma

```http
POST /login
Content-Type: application/x-www-form-urlencoded
X-XSRF-TOKEN: <CSRF_TOKEN>
```

Form verisi:

```text
email=<EMAIL>&password=<PASSWORD>
```

Başarılı girişte HTTP 200 döner ve oturum cookie'si oluşturulur.

### 3. Oturumdaki kullanıcıyı görüntüleme

```http
GET /api/users/me
Cookie: JSESSIONID=<SESSION_ID>
```

Bu endpoint giriş yapan kullanıcının bilgilerini döndürür.

### 4. Çıkış yapma

```http
POST /logout
Cookie: JSESSIONID=<SESSION_ID>
X-XSRF-TOKEN: <CSRF_TOKEN>
```

Başarılı çıkışta HTTP 200 döner ve oturum kapatılır.

### Kimlik doğrulama notları

- Kullanıcı oturumu `JSESSIONID` cookie'si üzerinden yönetilir.
- CSRF koruması yazma işlemlerinde geçerlidir.
- CSRF header adı `X-XSRF-TOKEN` şeklindedir.
- Token, `/api/auth/csrf` endpoint'inden alınmalıdır.
- ADMIN rolü gerektiren kullanıcı işlemleri yetkisiz kullanıcılara kapalıdır.
- Giriş yapılmamış isteklerde HTTP 401, yetkisiz işlemlerde HTTP 403 döner.

## Kullanıcı API

| Metot | Endpoint | Açıklama |
|---|---|---|
| GET | `/api/users` | Kullanıcıları listeler |
| POST | `/api/users` | Yeni kullanıcı oluşturur |
| GET | `/api/users/me` | Oturumdaki kullanıcıyı getirir |
| PATCH | `/api/users/{id}/active` | Kullanıcının aktiflik durumunu değiştirir |

### Kullanıcı listeleme filtreleri

`GET /api/users` endpoint'i aşağıdaki parametreleri destekler:

| Parametre | Açıklama |
|---|---|
| `q` | Ad ve e-posta üzerinden arama |
| `active` | Aktiflik durumuna göre filtreleme |
| `page` | Sayfa numarası |
| `size` | Sayfa boyutu |

Sayfa numarası 0 veya daha büyük, sayfa boyutu 1 ile 100 arasında olmalıdır.

### Kullanıcı izinleri

- Kullanıcı oluşturma işlemi ADMIN rolü gerektirir.
- Kullanıcı aktiflik durumunu değiştirme işlemi ADMIN rolü gerektirir.
- Kullanıcı kendi hesabını pasifleştiremez.
- Kullanıcı parolaları BCrypt ile hashlenir.
- API cevaplarında parola veya parola hash'i döndürülmez.

## Proje API

| Metot | Endpoint | Açıklama |
|---|---|---|
| POST | `/api/projects` | Yeni proje oluşturur |
| GET | `/api/projects` | Projeleri listeler |
| GET | `/api/projects/{id}` | Proje detayını getirir |
| PUT | `/api/projects/{id}` | Projeyi günceller |
| PATCH | `/api/projects/{id}/archive` | Projeyi arşivler |

### Proje listeleme filtreleri

`GET /api/projects` endpoint'i aşağıdaki parametreleri destekler:

| Parametre | Açıklama |
|---|---|
| `name` | Proje adına göre arama |
| `archived` | Arşiv durumuna göre filtreleme |
| `page` | Sayfa numarası |
| `size` | Sayfa boyutu |

Sayfa numarası 0 veya daha büyük, sayfa boyutu 1 ile 100 arasında olmalıdır.

### Proje oluşturma örneği

```http
POST /api/projects
Content-Type: application/json
Cookie: JSESSIONID=<SESSION_ID>
X-XSRF-TOKEN: <CSRF_TOKEN>
```

```json
{
  "name": "Hafta 6 Demo Projesi",
  "description": "Backend teslim kontrolü"
}
```

`createdBy` alanı istemciden alınmaz. Projeyi oluşturan kullanıcı oturum üzerinden belirlenir.

### Proje izinleri ve arşivleme

- Proje oluşturma işlemi giriş yapmış kullanıcı gerektirir.
- Proje güncelleme ve arşivleme işlemleri proje sahibi veya ADMIN tarafından yapılabilir.
- Arşivlenmiş projeler güncellenemez.
- Arşivlenmiş projeler okunabilir.
- Proje arşivlendiğinde alt kayıtlar otomatik olarak arşivlenmez.
- Arşivlenmiş projeye bağlı toplantı, görev ve karar kayıtlarında yeni değişiklik yapılması engellenir.

## HTTP hata kodları

| HTTP kodu | Açıklama |
|---|---|
| 400 Bad Request | Geçersiz istek veya sayfalama parametresi |
| 401 Unauthorized | Oturum açılmamış veya kimlik doğrulama başarısız |
| 403 Forbidden | Yetki yok veya CSRF doğrulaması başarısız |
| 404 Not Found | İstenen kayıt bulunamadı |
| 409 Conflict | İşlem mevcut kayıt durumuyla çelişiyor |

Hata cevapları ortak API hata yapısı üzerinden döndürülür.

## OpenAPI ve Swagger

OpenAPI yapılandırması `OpenApiConfig` sınıfında tanımlanmıştır.

Swagger arayüzü:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI JSON:

```text
http://localhost:8080/v3/api-docs
```

Swagger üzerinden kullanıcı ve proje endpoint'leri incelenebilir. Oturum gerektiren işlemler için giriş yapılmalı ve yazma işlemlerinde geçerli CSRF token gönderilmelidir.

## Frontend bağlantısı

Frontend uygulamasının origin adresi `FRONTEND_ORIGIN` ortam değişkeniyle yapılandırılır.

- Gerçek frontend origin adresi mentor ile doğrulanmalıdır.
- Cross-origin tarayıcı isteklerinde cookie gönderimi için `credentials: "include"` kullanılmalıdır.
- İsteklerde session cookie korunmalıdır.
- CSRF token, `/api/auth/csrf` cevabındaki `headerName` alanında belirtilen header üzerinden gönderilmelidir.
- Gerçek frontend adresi ve portu ekip tarafından belirlenen değerle kullanılmalıdır.

## Testler

Tüm testleri çalıştırmak için:

**Windows PowerShell:**

```powershell
.\mvnw.cmd clean test
```

**Linux / macOS:**

```sh
./mvnw clean test
```

Maven verify:

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress verify
```

PostgreSQL entegrasyon testlerini çalıştırmak için PostgreSQL servisinin açık ve `karardefteri_test` veritabanının oluşturulmuş olması gerekir.

Windows PowerShell:

```powershell
$env:DB_NAME = "karardefteri_test"
.\mvnw.cmd --batch-mode --no-transfer-progress -Ppostgres-it verify
```

Linux / macOS:

```sh
DB_NAME=karardefteri_test ./mvnw --batch-mode --no-transfer-progress -Ppostgres-it verify
```

Normal `verify` çalıştırması PostgreSQL entegrasyon testlerini çalıştırmaz. Bu testler `postgres-it` Maven profili üzerinden Failsafe ile çalıştırılır.

CI ortamında PostgreSQL servisi başlatılır ve entegrasyon testleri test veritabanı üzerinden gerçekleştirilir. Gerekli kontrolün adı `build-and-test` olarak korunmuştur.

## Paket yapısı ve ekip

Paket kökü `com.tein.karardefteri` şeklindedir. İş modüllerinde controller, service, repository, entity ve dto paketleri bulunur.

| Geliştirici | Modüller | Ön inceleme |
|---|---|---|
| Çağrı @ccagrimiracozlu | user, project | Buse @buse321 |
| Buse @buse321 | meeting, decision | Kardelen @kardelensimsek |
| Kardelen @kardelensimsek | task, summary | Çağrı @ccagrimiracozlu |

Mentor: **@ahmettkuurt**.

Her iş güncel main üzerinden açılan ayrı branch'te geliştirilir. Ön inceleme sonrası mentor son incelemeyi ve merge işlemini yapar.

- [Mimari ve yeni özellik geliştirme sırası](ARCHITECTURE.md)
- [Branch ve PR çalışma düzeni](CONTRIBUTING.md)

Yeni migration sürümleri ekip içinde koordine edilmelidir. Controller yalnızca service katmanını, service ise repository katmanını çağırır. Entity'ler HTTP cevabında doğrudan döndürülmemeli, DTO kullanılmalıdır.