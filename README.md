# Практикум ORM

Итоговый проект по Hibernate — серверная часть учебной платформы на Java 21 и Spring Boot. Преподаватель добавляет к уроку домашнее задание, студент сдаёт решение, а после проверки видит оценку и комментарий. Для тестов проверку делает сам сервер. Курсы, работы и результаты хранятся в PostgreSQL.

## Как запустить

Проще всего через Docker Desktop. Для первого запуска нужен интернет, чтобы скачать образы и зависимости. Команды ниже я запускаю в PowerShell из папки с `compose.yaml`.

```powershell
if (!(Test-Path -LiteralPath .env) -and !$env:DB_PASSWORD) {
    Set-Content -LiteralPath .env -Encoding ascii -Value ('DB_PASSWORD=' + [guid]::NewGuid().ToString('N'))
}
docker compose up --build -d
docker compose logs -f app
```

Когда в логе появится `Started CampusApplication`, можно нажать Ctrl+C и открыть [список курсов](http://localhost:8080/api/courses). В IntelliJ IDEA для запуска есть конфигурация **Campus Docker**. Для неё тоже понадобится пароль в `.env` или в окружении IDE.

Пароль из примера генерируется один раз и остаётся в локальном `.env`. Этот файл исключён из Git. В Bash можно создать его вручную, записать строку `DB_PASSWORD=свой_пароль` и выполнить ту же команду `docker compose up --build -d`.

При первом запуске PostgreSQL создаёт базу `campus` и пользователя `campus`. Затем Hibernate создаёт таблицы, а приложение добавляет курс «Основы Hibernate» с двумя модулями. Остановить приложение и базу можно командой `docker compose down`. Данные останутся в томе `campus-data`. Для следующего запуска нужен прежний пароль. Если задать `DB_PASSWORD` в переменных окружения, Compose возьмёт значение оттуда.

## Что посмотреть после запуска

В демоданных Анна Соколова ведёт курс, а Мария Волкова уже сдала домашку и прошла тест. На её примере удобно посмотреть, чем отличается результат домашки от результата теста.

```powershell
$api = 'http://localhost:8080/api'
$maria = (Invoke-RestMethod "$api/users") | Where-Object email -eq 'maria@example.org'

(Invoke-RestMethod "$api/users/$($maria.id)/submissions") | Select-Object title, score, maxScore, feedback
(Invoke-RestMethod "$api/users/$($maria.id)/results") | Select-Object title, score, total
```

На свежей базе у Марии будет **10 из 10** за задание «Связь курса и модулей» и **2 из 2** за тест. У пользователей есть роли, а входа по логину и паролю в учебной версии нет. В запросе на сдачу работы передаётся `studentId`, при выставлении оценки — `teacherId`. Сервис проверяет, записан ли студент на курс и ведёт ли его указанный преподаватель.

## Как устроена модель

В проекте 15 JPA-сущностей. Несколько решений лучше всего видны на конкретных примерах.

- **Запись на курс.** Я вынес её в отдельную сущность `Enrollment`, потому что у записи есть дата и статус. Когда студент отписывается, статус меняется на `WITHDRAWN`. При повторной записи активируется та же строка, поэтому оценки сохраняются. Курс с историей записей удалить нельзя. Черновик можно удалить вместе с модулями, уроками, заданиями и тестами.
- **Профиль и теги.** У пользователя может быть один профиль. Для связи курсов с тегами хватило `@ManyToMany` и таблицы `course_tag`. Один тег можно поставить нескольким курсам, и он сохранится при удалении черновика.
- **Программа курса.** Курс привязан к преподавателю и категории. Порядок модулей и уроков задаёт поле `position`, а расписание строится по времени занятия. Коллекции загружаются лениво, `open-in-view` отключён. Для карточки курса я собираю DTO внутри транзакции. В тесте `detachedCollectionIsLazy` можно увидеть, что произойдёт при обращении к незагруженным модулям после закрытия сессии.
- **Работы, тесты и отзывы.** Студент может отправить одно решение на задание до дедлайна. До проверки поле `score` пустое. В каждом модуле может быть один тест, у каждого вопроса минимум два варианта и один правильный ответ. Каждая попытка сохраняется отдельно. Записанный студент также может оставить один отзыв с оценкой от 1 до 5.

Классы лежат в `src/main/java/ru/campus`. В `domain` находятся сущности, в `repository` — репозитории Spring Data JPA. Правила записи, сдачи и проверки работ я собрал в `service`. В `api` лежат контроллеры, DTO и обработка ошибок, в `demo` — код, который наполняет пустую базу. Настройки подключения находятся в `src/main/resources`, тесты — в `src/test`.

## Работа с API

Все адреса начинаются с `/api`. Запросы с телом принимают JSON (`Content-Type: application/json`). ID преподавателя и категории можно получить через `GET /api/users` и `GET /api/categories`. Например, чтобы создать курс, отправьте такой запрос, подставив свои ID.

```http
POST /api/courses
Content-Type: application/json

{"title":"JPA на практике","description":"Разбираем связи между сущностями","teacherId":1,"categoryId":1,"tagIds":[]}
```

В ответе придёт `id` курса. Используйте его в следующих запросах. В таблице ниже — примеры тел для создания одного модуля, урока и задания. Даты передаются с часовым поясом, дедлайн задания должен быть в будущем.

| Запрос | Пример тела |
|---|---|
| `POST /api/courses/{id}/modules` | `{"title":"Связи","position":1}` |
| `POST /api/modules/{id}/lessons` | `{"title":"Курс и модуль","content":"Разбираем внешний ключ","position":1,"scheduledAt":"2027-02-01T10:00:00Z"}` |
| `POST /api/lessons/{id}/assignments` | `{"teacherId":1,"title":"Модель курса","description":"Укажите, где хранится внешний ключ","dueAt":"2027-02-08T10:00:00Z","maxScore":10}` |

Дальше студент записывается через `POST /api/courses/{id}/enrollments/{studentId}` и отправляет решение в `POST /api/assignments/{id}/submissions`, например `{"studentId":2,"content":"Внешний ключ хранится в таблице модулей"}`. Чтобы оценить работу, преподаватель передаёт `{"teacherId":1,"score":8,"feedback":"Добавьте пример аннотации"}` в `PATCH /api/submissions/{id}`.

<details>
<summary>Пример создания и прохождения теста</summary>

Для создания теста отправьте JSON в `POST /api/modules/{id}/quiz`.

```json
{
  "teacherId": 1,
  "title": "Маппинг",
  "questions": [{
    "text": "Какая аннотация отмечает первичный ключ?",
    "options": [
      {"text": "@Id", "correct": true},
      {"text": "@Table", "correct": false}
    ]
  }]
}
```

Студент получает вопросы через `GET /api/quizzes/{id}`. Чтобы отправить ответы, нужен `POST /api/quizzes/{id}/attempts`. Например, тело `{"studentId":2,"answers":{"7":12}}` означает, что на вопрос 7 студент выбрал вариант 12. Сервер проверяет, принадлежит ли вариант этому вопросу, и возвращает число правильных ответов и общее число вопросов.

</details>

<details>
<summary>Все эндпойнты и форматы ответов</summary>

| Метод и путь | Тело | Ответ |
|---|---|---|
| `GET /api/users` | — | `List<Person>` |
| `POST /api/users` | `NewUser` | `Person` |
| `GET /api/categories` | — | `List<Ref>` |
| `POST /api/categories` | `Name` | `Ref` |
| `GET /api/tags` | — | `List<Ref>` |
| `POST /api/tags` | `Name` | `Ref` |
| `GET /api/courses` | — | `List<CourseItem>` |
| `POST /api/courses` | `CourseForm` | `CourseItem` |
| `GET /api/courses/{id}` | — | `CoursePage` |
| `PUT /api/courses/{id}` | `CourseForm` | `CourseItem` |
| `DELETE /api/courses/{id}` | — | 204 |
| `POST /api/courses/{id}/modules` | `ModuleForm` | `ModuleItem` |
| `POST /api/modules/{id}/lessons` | `LessonForm` | `LessonItem` |
| `GET /api/courses/{id}/schedule` | — | `List<LessonItem>` |
| `POST /api/courses/{id}/enrollments/{studentId}` | — | 201 |
| `DELETE /api/courses/{id}/enrollments/{studentId}` | — | 204 |
| `GET /api/courses/{id}/students` | — | `List<Person>` |
| `GET /api/users/{id}/courses` | — | `List<CourseItem>` |
| `GET /api/courses/{id}/reviews` | — | `List<Review>` |
| `POST /api/courses/{id}/reviews` | `ReviewForm` | `Review` |
| `POST /api/lessons/{id}/assignments` | `Task` | `TaskItem` |
| `POST /api/assignments/{id}/submissions` | `Work` | `WorkItem` |
| `PATCH /api/submissions/{id}` | `Grade` | `WorkItem` |
| `GET /api/assignments/{id}/submissions` | — | `List<WorkItem>` |
| `GET /api/users/{id}/submissions` | — | `List<WorkItem>` |
| `POST /api/modules/{id}/quiz` | `QuizForm` | `QuizPage` |
| `GET /api/quizzes/{id}` | — | `QuizPage` |
| `POST /api/quizzes/{id}/attempts` | `Attempt` | `Result` |
| `GET /api/quizzes/{id}/attempts` | — | `List<Result>` |
| `GET /api/users/{id}/results` | — | `List<Result>` |

Поля запросов описаны в [Requests.java](src/main/java/ru/campus/api/Requests.java), поля ответов — в [Views.java](src/main/java/ru/campus/api/Views.java). При создании API возвращает `201`, при чтении и изменении — `200`, при удалении — `204`. Причина ошибки приходит в поле `detail`. Например, неверный формат оценки даёт `400`, сдача без записи на курс — `403`, неизвестный курс — `404`, а повторная сдача одной работы — `409`.

</details>

## Запуск с локальным PostgreSQL

Для этого варианта понадобятся JDK 21 и PostgreSQL. Создайте пользователя `campus` и пустую базу `campus` с ним в качестве владельца. Укажите путь к JDK в `JAVA_HOME` и запустите приложение из корня проекта.

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/campus'
$env:DB_USER = 'campus'
$env:DB_PASSWORD = Read-Host 'Пароль пользователя campus'
.\mvnw.cmd spring-boot:run
```

На Linux и macOS команда запуска — `sh mvnw spring-boot:run`. Maven Wrapper сам скачает Maven и зависимости. По умолчанию включён профиль `dev` с `ddl-auto=update`. Если нужна пустая база для своих примеров, задайте `CAMPUS_DEMO=false` перед первым запуском.

## Тесты

Для полного прогона нужны JDK 21 и запущенный Docker. Команда для PowerShell приведена ниже.

```powershell
.\mvnw.cmd verify
```

На Linux и macOS — `sh mvnw verify`. Testcontainers поднимет отдельный PostgreSQL 18. Тесты проверяют, например, что при удалении курса сохраняются общие теги, повторная сдача работы отклоняется, а дробная оценка `10.9` возвращает `400`. Отдельно проверяются каскады, ленивая загрузка и подсчёт баллов за тест. Отчёты Maven лежат в `target/surefire-reports`. Тот же прогон настроен в GitHub Actions для push и pull request.

Можно запустить тесты и на своём PostgreSQL. Для этого нужна **отдельная пустая база с именем `campus_test`**. Профиль `test` использует `create-drop` и удаляет созданные Hibernate таблицы после прогона.

```powershell
$env:CAMPUS_TEST_URL = 'jdbc:postgresql://localhost:5432/campus_test'
$env:CAMPUS_TEST_USER = 'campus'
$env:CAMPUS_TEST_PASSWORD = Read-Host 'Пароль тестовой базы'
.\mvnw.cmd verify
```

## Примечание 
Для форматирования текста в README использовал ChatGPT