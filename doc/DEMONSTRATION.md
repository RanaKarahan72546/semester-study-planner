# Study Planner: demonstration and study guide

Team: Rana Betül Karahan (72546), Eyüp Ensar Demirel (74062).

This guide covers a reproducible local demonstration. Confirm this demonstration
route with the lecturer where agreement is required. No public deployment is
provided, and localhost is accessible only on the demonstration computer.

## 1. Prepare the computer before class

1. Install a full JDK 21 and Maven 3.6.3 or later from their official sources.
2. Open the repository on GitHub, choose **Code > Download ZIP**, and extract it.
3. Open a terminal in the extracted folder containing `pom.xml`.
4. Run `java -version` and `mvn -version`. Both must refer to Java 21.
5. Run `mvn clean verify`. Wait for **BUILD SUCCESS** and six passing tests.
   The first build downloads dependencies, so do this before class.
6. Run `mvn spring-boot:run`. Keep that terminal open.
7. Open **http://localhost:8080/** in a browser.

If the `mvn` command is not recognized, Maven is not on PATH. If Java is the
wrong version, select JDK 21 through JAVA_HOME/PATH. If port 8080 is occupied,
stop the other application before starting this one. Do not remove the `data`
folder when testing persistence. The HTML file must be served by the Java
application; double-clicking `index.html` does not start the API.

After building, the alternative startup command is:

```sh
java -jar target/semester-study-planner-1.0.0.jar
```

## 2. Classroom walkthrough

Use only fictional tasks. The initial database is empty; screenshots are
examples and are not preloaded records.

1. **Create:** enter `Review SQL joins`, course `Databases`, priority `High`,
   progress `To do`, and yesterday's date. Click **Save task**. Show that the
   task appears and the dashboard totals change.
2. Add a second task with a future date and a different priority.
3. **Read and filter:** enter `sql` in search, choose `To do` and `High`, and
   tick **Only overdue, unfinished tasks**. Click **Apply filters**. Explain
   that the conditions are combined and only the matching task is displayed.
4. **Clear:** click **Clear filters**. Show that all four filter controls reset
   and the full list returns. This is Eyüp's merged contribution.
5. **Update:** click **Edit** on the SQL task. Change its title to
   `Review SQL joins and transactions`, then save. Show the changed record.
6. **Complete and reopen:** click **Complete**, show the completed count and
   overdue count changing, then click **Reopen**.
7. **Persistence:** refresh the page, then stop the Java process with `Ctrl+C`
   and start it again from the same directory. Reopen localhost. Show that
   the edited task is still present. H2 stores it on disk, not in localStorage.
8. **Delete:** create a temporary fictional task and delete that task. Show
   that it disappears and totals update. Keep the main demo records.
9. **REST:** open `http://localhost:8080/api/tasks` and
   `http://localhost:8080/api/tasks/summary` to show the actual JSON responses.
   More request examples are in [requests.http](requests.http).
10. **Teamwork and tests:** show [merged PR #1](https://github.com/RanaKarahan72546/semester-study-planner/pull/1),
    the README architecture, and the six passing integration tests.

A deadline today is not overdue. Completed or undated tasks are not overdue.
Dashboard totals cover all records even when the visible list is filtered.

## 3. Understand the code

| File | Responsibility |
|---|---|
| `src/main/resources/static/index.html` | Form, filter controls, dashboard and task list containers |
| `src/main/resources/static/app.js` | Reads forms, calls the REST API, renders records and handles buttons |
| `src/main/java/pl/vistula/planner/TaskController.java` | Routes HTTP GET, POST, PUT and DELETE requests |
| `src/main/java/pl/vistula/planner/TaskInput.java` | Validates incoming fields |
| `src/main/java/pl/vistula/planner/TaskService.java` | Applies search, sorting, overdue rules and dashboard calculations |
| `src/main/java/pl/vistula/planner/TaskRepository.java` | Uses Spring Data JPA to access records |
| `src/main/java/pl/vistula/planner/Task.java` | Maps a task to the `study_tasks` database table |
| `src/main/java/pl/vistula/planner/ApiErrors.java` | Returns validation and missing-record error responses |
| `src/test/java/pl/vistula/planner/TaskApiTest.java` | Six integration tests with an isolated H2 database |

Follow one task creation through the code: the JavaScript form handler sends
JSON with POST `/api/tasks`; the controller validates the body; the service
saves through the repository; H2 assigns the ID; the API returns status 201
and the saved task. The interface reloads the list and dashboard.

Practise explaining the difference between POST (create), GET (read), PUT
(replace editable fields) and DELETE (remove). Explain why missing IDs return
404, invalid fields return 400, and why the H2 file survives a process restart.
Practise changing a small field, filter or validation rule independently.

## 4. Türkçe çalışma notları

Önce 1. bölümdeki kurulum ve başlatma adımlarını kendi bilgisayarında uygula.
Java 21 ve Maven kurulmadan bu proje çift tıklayarak açılmaz. Komutları
`pom.xml` dosyasının bulunduğu klasörde çalıştır.

Hocaya anlatırken şu akışı kendi cümlelerinle açıklayabilmelisin:

- HTML ekrandaki formu ve düğmeleri oluşturur. JavaScript formdan veriyi alır.
- JavaScript, Java sunucuya HTTP isteği gönderir. Görev eklerken POST kullanır.
- Controller isteği karşılar. Service kuralları uygular. Repository veriyi H2'ye kaydeder.
- JSON, tarayıcı ile sunucu arasında taşınan veri biçimidir.
- Görevler tarayıcı hafızasında değil, `data/study-planner.mv.db` dosyasında tutulur.
- Yenilemek ve Java uygulamasını kapatıp açmak kayıtları silmez. Aynı klasörden başlatmalısın.
- Arama, öncelik, durum ve gecikme filtreleri birlikte uygulanır.
- Gecikmiş görev, Varşova tarihine göre tarihi geçmiş ve tamamlanmamış görevdir.
- Clear filters tüm filtreleri sıfırlar. Eyüp bu düğmeyi ve olay işleyicisini PR ile ekledi.
- Testlerin geçmesi uygulamanın çalıştığına kanıttır; kodu anladığının yerine geçmez.

Çalışma sırası: önce görev ekle/düzenle/sil; sonra filtreleri dene; sonra
yeniden başlatıp kalıcılığı göster; en son tablodaki kaynak dosyaları sırayla
açıp yukarıdaki veri akışını takip et. Ezber bir konuşma yerine her adımı
kendin uygulayıp neden çalıştığını açıklamaya hazırlan.

## 5. Platon submission

Use the **Semester Project – Team Project IT** assignment's main answer field.
Paste the repository URL, team members and a clear local-demonstration note.
Use **WYŚLIJ** to submit; saving a draft is not submission. Check that the
status changes to awaiting assessment. Each student should submit through
their own Platon account according to the lecturer's instructions.

Repository: https://github.com/RanaKarahan72546/semester-study-planner

Deadline: **2 January 2027, 23:59, Europe/Warsaw**.
