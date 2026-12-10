package com.montazh.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Порядок переводов в каждой строке: ru, en, uk, he. */
private val T: Map<String, Array<String>> = mapOf(
    "app" to arrayOf("Монтаж", "Montazh", "Монтаж", "התקנות"),
    "projects" to arrayOf("Проекты", "Projects", "Проєкти", "פרויקטים"),
    "all_projects" to arrayOf("Все проекты", "All projects", "Усі проєкти", "כל הפרויקטים"),
    "total" to arrayOf("Всего", "Total", "Усього", "סה״כ"),
    "in_work" to arrayOf("В работе", "In progress", "У роботі", "בעבודה"),
    "waiting" to arrayOf("Ждут", "Waiting", "Чекають", "ממתינים"),
    "can_today" to arrayOf("Сегодня можно продолжать", "Can continue today", "Сьогодні можна продовжувати", "אפשר להמשיך היום"),
    "no_projects" to arrayOf("Пока нет ни одного проекта. Создайте первый.", "No projects yet. Create the first one.", "Поки немає жодного проєкту. Створіть перший.", "עדיין אין פרויקטים. צרו את הראשון."),
    "new_project" to arrayOf("Новый проект", "New project", "Новий проєкт", "פרויקט חדש"),
    "first_name" to arrayOf("Имя", "First name", "Ім’я", "שם פרטי"),
    "last_name" to arrayOf("Фамилия", "Last name", "Прізвище", "שם משפחה"),
    "phone" to arrayOf("Телефон", "Phone", "Телефон", "טלפון"),
    "call" to arrayOf("Позвонить", "Call", "Зателефонувати", "להתקשר"),
    "city" to arrayOf("Город", "City", "Місто", "עיר"),
    "address" to arrayOf("Адрес", "Address", "Адреса", "כתובת"),
    "equipment" to arrayOf("Оборудование (модель, мощность)", "Equipment (model, capacity)", "Обладнання (модель, потужність)", "ציוד (דגם, הספק)"),
    "works_inside" to arrayOf("Работы вы добавите сами внутри проекта.", "You add the works yourself inside the project.", "Роботи ви додасте самі всередині проєкту.", "את העבודות מוסיפים בעצמכם בתוך הפרויקט."),
    "choose_contact" to arrayOf("Выбрать из контактов", "Choose from contacts", "Обрати з контактів", "בחירה מאנשי הקשר"),
    "no_contacts" to arrayOf("Нет доступа к контактам", "No access to contacts", "Немає доступу до контактів", "אין גישה לאנשי הקשר"),
    "cancel" to arrayOf("Отмена", "Cancel", "Скасувати", "ביטול"),
    "create" to arrayOf("Создать", "Create", "Створити", "יצירה"),
    "back" to arrayOf("Назад", "Back", "Назад", "חזרה"),
    "works" to arrayOf("Работы", "Works", "Роботи", "עבודות"),
    "materials" to arrayOf("Материалы", "Materials", "Матеріали", "חומרים"),
    "drawings" to arrayOf("Чертежи", "Drawings", "Креслення", "שרטוטים"),
    "log" to arrayOf("Журнал", "Log", "Журнал", "יומן"),
    "add_first_work" to arrayOf("Добавьте первую работу. В каждой работе свои статус, фото и материалы.", "Add the first work. Each work has its own status, photos and materials.", "Додайте першу роботу. У кожної роботи свої статус, фото та матеріали.", "הוסיפו עבודה ראשונה. לכל עבודה יש סטטוס, תמונות וחומרים."),
    "new_work" to arrayOf("Новая работа", "New work", "Нова робота", "עבודה חדשה"),
    "add_work" to arrayOf("Добавить работу", "Add work", "Додати роботу", "הוספת עבודה"),
    "add" to arrayOf("Добавить", "Add", "Додати", "הוספה"),
    "left_deliver" to arrayOf("Осталось привезти", "Left to deliver", "Залишилось привезти", "נותר לספק"),
    "proj_materials" to arrayOf("Материалы проекта", "Project materials", "Матеріали проєкту", "חומרי הפרויקט"),
    "general_materials" to arrayOf("Общие материалы", "General materials", "Загальні матеріали", "חומרים כלליים"),
    "work_materials" to arrayOf("Материалы для этой работы", "Materials for this work", "Матеріали для цієї роботи", "חומרים לעבודה זו"),
    "no_materials" to arrayOf("Материалов пока нет. Добавьте, что нужно привезти.", "No materials yet. Add what needs to be delivered.", "Матеріалів поки немає. Додайте, що потрібно привезти.", "עדיין אין חומרים. הוסיפו מה צריך לספק."),
    "nothing_added" to arrayOf("Пока ничего не добавлено", "Nothing added yet", "Поки нічого не додано", "עדיין לא נוסף דבר"),
    "material" to arrayOf("Материал", "Material", "Матеріал", "חומר"),
    "quantity" to arrayOf("Количество", "Quantity", "Кількість", "כמות"),
    "what_bring" to arrayOf("Что привезти", "What to bring", "Що привезти", "מה להביא"),
    "qty" to arrayOf("Кол-во", "Qty", "К-сть", "כמות"),
    "add_material" to arrayOf("Добавить материал", "Add material", "Додати матеріал", "הוספת חומר"),
    "del_material" to arrayOf("Удалить материал", "Delete material", "Видалити матеріал", "מחיקת חומר"),
    "no_drawings" to arrayOf("Чертежей пока нет. Загрузите PDF.", "No drawings yet. Upload a PDF.", "Креслень поки немає. Завантажте PDF.", "עדיין אין שרטוטים. העלו PDF."),
    "add_drawing" to arrayOf("Добавить чертёж (PDF)", "Add drawing (PDF)", "Додати креслення (PDF)", "הוספת שרטוט (PDF)"),
    "no_pdf_app" to arrayOf("Нет приложения для просмотра PDF", "No app to open PDF", "Немає застосунку для PDF", "אין אפליקציה לפתיחת PDF"),
    "log_empty" to arrayOf("Здесь появятся события проекта.", "Project events will appear here.", "Тут з’являться події проєкту.", "כאן יופיעו אירועי הפרויקט."),
    "photos" to arrayOf("Фотографии", "Photos", "Фотографії", "תמונות"),
    "camera" to arrayOf("Камера", "Camera", "Камера", "מצלמה"),
    "gallery" to arrayOf("Галерея", "Gallery", "Галерея", "גלריה"),
    "add_first_photo" to arrayOf("Добавьте первое фото", "Add the first photo", "Додайте перше фото", "הוסיפו תמונה ראשונה"),
    "status" to arrayOf("Статус", "Status", "Статус", "סטטוס"),
    "work_status" to arrayOf("Статус работы", "Work status", "Статус роботи", "סטטוס עבודה"),
    "why_waiting" to arrayOf("Почему ждём", "Why we are waiting", "Чому чекаємо", "למה ממתינים"),
    "choose_reason" to arrayOf("Выберите причину", "Choose a reason", "Оберіть причину", "בחרו סיבה"),
    "no_reason" to arrayOf("причина не указана", "reason not set", "причину не вказано", "לא צוינה סיבה"),
    "when_continue" to arrayOf("Когда можно продолжить", "When we can continue", "Коли можна продовжити", "מתי אפשר להמשיך"),
    "notes" to arrayOf("Заметки", "Notes", "Нотатки", "הערות"),
    "notes_hint" to arrayOf("Договорённости, размеры, что учесть", "Agreements, dimensions, things to consider", "Домовленості, розміри, що врахувати", "הסכמות, מידות, מה לקחת בחשבון"),
    "del_project" to arrayOf("Удалить проект", "Delete project", "Видалити проєкт", "מחיקת פרויקט"),
    "del_project_q" to arrayOf("Точно удалить проект?", "Really delete the project?", "Точно видалити проєкт?", "למחוק את הפרויקט?"),
    "del_work" to arrayOf("Удалить работу", "Delete work", "Видалити роботу", "מחיקת עבודה"),
    "del_work_q" to arrayOf("Точно удалить работу?", "Really delete the work?", "Точно видалити роботу?", "למחוק את העבודה?"),
    "del_file_q" to arrayOf("Удалить файл?", "Delete the file?", "Видалити файл?", "למחוק את הקובץ?"),
    "del_photo_q" to arrayOf("Удалить фото?", "Delete the photo?", "Видалити фото?", "למחוק את התמונה?"),
    "del_undone" to arrayOf("Отменить это будет нельзя.", "This cannot be undone.", "Скасувати це буде неможливо.", "לא ניתן לבטל פעולה זו."),
    "delete" to arrayOf("Удалить", "Delete", "Видалити", "מחיקה"),
    "close" to arrayOf("Закрыть", "Close", "Закрити", "סגירה"),
    "enter_name" to arrayOf("Укажите имя или фамилию", "Enter a first or last name", "Вкажіть ім’я або прізвище", "הזינו שם פרטי או משפחה"),
    "enter_material" to arrayOf("Укажите материал", "Enter the material", "Вкажіть матеріал", "הזינו חומר"),
    "enter_work" to arrayOf("Укажите название работы", "Enter the work name", "Вкажіть назву роботи", "הזינו שם עבודה"),
    "sorting" to arrayOf("Сортировка", "Sorting", "Сортування", "מיון"),
    "by_date" to arrayOf("По дате", "By date", "За датою", "לפי תאריך"),
    "by_first" to arrayOf("По имени", "By first name", "За ім’ям", "לפי שם פרטי"),
    "by_last" to arrayOf("По фамилии", "By last name", "За прізвищем", "לפי שם משפחה"),
    "by_city" to arrayOf("По городу", "By city", "За містом", "לפי עיר"),
    "menu" to arrayOf("Меню", "Menu", "Меню", "תפריט"),
    "language" to arrayOf("Язык", "Language", "Мова", "שפה"),
    "done" to arrayOf("Готово", "Done", "Готово", "הושלם"),
    "of" to arrayOf("из", "of", "з", "מתוך"),
    "until" to arrayOf("до", "until", "до", "עד"),
    "no_works" to arrayOf("Работы не добавлены", "No works added", "Роботи не додані", "לא נוספו עבודות"),
    "can_continue" to arrayOf("Можно продолжать", "You can continue", "Можна продовжувати", "אפשר להמשיך"),
    "project_created" to arrayOf("Проект создан", "Project created", "Проєкт створено", "הפרויקט נוצר"),
    "ev_work_added" to arrayOf("Добавлена работа", "Work added", "Додано роботу", "נוספה עבודה"),
    "ev_work_deleted" to arrayOf("Удалена работа", "Work deleted", "Видалено роботу", "נמחקה עבודה"),
    "ev_drawing" to arrayOf("Добавлен чертёж", "Drawing added", "Додано креслення", "נוסף שרטוט"),
    "ev_material" to arrayOf("Материал добавлен", "Material added", "Матеріал додано", "נוסף חומר"),
    "ev_photo" to arrayOf("Добавлено фото", "Photo added", "Додано фото", "נוספה תמונה"),
    "email" to arrayOf("Почта", "Email", "Пошта", "דוא״ל"),
    "edit_client" to arrayOf("Данные клиента", "Client details", "Дані клієнта", "פרטי הלקוח"),
    "edit" to arrayOf("Изменить", "Edit", "Змінити", "עריכה"),
    "save" to arrayOf("Сохранить", "Save", "Зберегти", "שמירה"),
    "whatsapp" to arrayOf("WhatsApp", "WhatsApp", "WhatsApp", "WhatsApp"),
    "waze" to arrayOf("Waze", "Waze", "Waze", "Waze"),
    "no_phone" to arrayOf("Телефон не указан", "No phone saved", "Телефон не вказано", "לא נשמר טלפון"),
    "no_email" to arrayOf("Почта не указана", "No email saved", "Пошту не вказано", "לא נשמר דוא״ל"),
    "no_address" to arrayOf("Адрес не указан", "No address saved", "Адресу не вказано", "לא נשמרה כתובת"),
    "no_app" to arrayOf("Приложение не установлено", "App is not installed", "Застосунок не встановлено", "האפליקציה אינה מותקנת"),
    "loading_photo" to arrayOf("Фото сохраняется…", "Saving the photo…", "Фото зберігається…", "התמונה נשמרת…"),
    "loading_file" to arrayOf("Файл загружается…", "Loading the file…", "Файл завантажується…", "הקובץ נטען…"),
    "loading" to arrayOf("Загрузка…", "Loading…", "Завантаження…", "טוען…"),
    "delivered" to arrayOf("Привезено", "Delivered", "Привезено", "סופק"),
    "used" to arrayOf("Использовано", "Used", "Використано", "נוצל"),
    "check_materials" to arrayOf("Проверьте материалы", "Check the materials", "Перевірте матеріали", "בדקו את החומרים"),
    "to_deliver" to arrayOf("Нужно привезти", "To deliver", "Треба привезти", "צריך להביא"),
    "not_used" to arrayOf("Не отмечено использованных", "Not marked as used", "Не позначено використаних", "לא סומנו כמנוצלים"),
    "open_materials" to arrayOf("Открыть материалы", "Open materials", "Відкрити матеріали", "פתיחת החומרים"),
    "ok" to arrayOf("Понятно", "Got it", "Зрозуміло", "הבנתי"),
    "later" to arrayOf("Позже", "Later", "Пізніше", "אחר כך"),
    "file_error" to arrayOf("Не удалось открыть файл", "Could not open the file", "Не вдалося відкрити файл", "לא ניתן לפתוח את הקובץ"),
    "stage" to arrayOf("Этап", "Stage", "Етап", "שלב"),
    "g0" to arrayOf("Замер", "Measuring", "Замір", "מדידה"),
    "g1" to arrayOf("Смета отправлена", "Quote sent", "Кошторис надіслано", "ההצעה נשלחה"),
    "g2" to arrayOf("Согласовано", "Approved", "Погоджено", "אושר"),
    "g3" to arrayOf("Монтаж", "Installation", "Монтаж", "התקנה"),
    "g4" to arrayOf("Закрыт", "Closed", "Закрито", "סגור"),
    "visits" to arrayOf("Визиты", "Visits", "Візити", "ביקורים"),
    "visit" to arrayOf("Визит", "Visit", "Візит", "ביקור"),
    "add_visit" to arrayOf("Назначить визит", "Schedule a visit", "Призначити візит", "קביעת ביקור"),
    "no_visits" to arrayOf("Визиты не назначены", "No visits scheduled", "Візити не призначені", "לא נקבעו ביקורים"),
    "v0" to arrayOf("Замер", "Measuring", "Замір", "מדידה"),
    "v1" to arrayOf("Монтаж", "Installation", "Монтаж", "התקנה"),
    "v2" to arrayOf("Доделка", "Finishing", "Доробка", "השלמה"),
    "v3" to arrayOf("Сервис", "Service", "Сервіс", "שירות"),
    "visit_done" to arrayOf("Состоялся", "Completed", "Відбувся", "התקיים"),
    "visit_kind" to arrayOf("Тип визита", "Visit type", "Тип візиту", "סוג הביקור"),
    "date" to arrayOf("Дата", "Date", "Дата", "תאריך"),
    "time" to arrayOf("Время", "Time", "Час", "שעה"),
    "today" to arrayOf("Сегодня", "Today", "Сьогодні", "היום"),
    "tomorrow" to arrayOf("Завтра", "Tomorrow", "Завтра", "מחר"),
    "overdue" to arrayOf("Просрочено", "Overdue", "Прострочено", "באיחור"),
    "upcoming" to arrayOf("Дальше", "Later", "Далі", "בהמשך"),
    "calendar" to arrayOf("Календарь", "Calendar", "Календар", "יומן"),
    "to_phone_calendar" to arrayOf("В календарь телефона", "To phone calendar", "До календаря телефона", "ליומן הטלפון"),
    "documents" to arrayOf("Документы", "Documents", "Документи", "מסמכים"),
    "add_document" to arrayOf("Добавить документ (PDF)", "Add document (PDF)", "Додати документ (PDF)", "הוספת מסמך (PDF)"),
    "no_documents" to arrayOf("Документов пока нет.", "No documents yet.", "Документів поки немає.", "עדיין אין מסמכים."),
    "doc_kind" to arrayOf("Тип документа", "Document type", "Тип документа", "סוג המסמך"),
    "d0" to arrayOf("Чертёж", "Drawing", "Креслення", "שרטוט"),
    "d1" to arrayOf("Смета", "Quote", "Кошторис", "הצעת מחיר"),
    "d2" to arrayOf("Подписанная смета", "Signed quote", "Підписаний кошторис", "הצעת מחיר חתומה"),
    "d3" to arrayOf("Акт", "Handover", "Акт", "פרוטוקול מסירה"),
    "d4" to arrayOf("Счёт", "Invoice", "Рахунок", "חשבונית"),
    "d5" to arrayOf("Другое", "Other", "Інше", "אחר"),
    "ask_install_date" to arrayOf("Назначить дату монтажа?", "Schedule the installation date?", "Призначити дату монтажу?", "לקבוע תאריך התקנה?"),
    "ask_next_visit" to arrayOf("Остались незаконченные работы. Назначить следующий визит?", "Some works are unfinished. Schedule the next visit?", "Залишились незавершені роботи. Призначити наступний візит?", "נותרו עבודות שלא הושלמו. לקבוע ביקור נוסף?"),
    "yes" to arrayOf("Да", "Yes", "Так", "כן"),
    "no" to arrayOf("Нет", "No", "Ні", "לא"),
    "photos_of_visit" to arrayOf("Фото визита", "Visit photos", "Фото візиту", "תמונות הביקור"),
    "del_visit_q" to arrayOf("Удалить визит?", "Delete the visit?", "Видалити візит?", "למחוק את הביקור?"),
    "ev_visit" to arrayOf("Визит", "Visit", "Візит", "ביקור"),
    "ev_stage" to arrayOf("Этап", "Stage", "Етап", "שלב"),
    "st0" to arrayOf("Не начато", "Not started", "Не розпочато", "לא התחיל"),
    "st1" to arrayOf("В работе", "In progress", "У роботі", "בעבודה"),
    "st2" to arrayOf("Ждём", "Waiting", "Чекаємо", "ממתינים"),
    "st3" to arrayOf("Готово", "Done", "Готово", "הושלם"),
    "m0" to arrayOf("Нужно", "Needed", "Потрібно", "נדרש"),
    "m1" to arrayOf("Куплено", "Bought", "Куплено", "נרכש"),
    "m2" to arrayOf("Привезено", "Delivered", "Привезено", "סופק"),
    "m3" to arrayOf("Установлено", "Installed", "Встановлено", "הותקן"),
    "r0" to arrayOf("Нет материала", "No material", "Немає матеріалу", "אין חומר"),
    "r1" to arrayOf("Ждём клиента или доступ", "Waiting for client or access", "Чекаємо клієнта або доступ", "ממתינים ללקוח או לגישה"),
    "r2" to arrayOf("Погода", "Weather", "Погода", "מזג אוויר"),
    "r3" to arrayOf("Ждём другую бригаду", "Waiting for another crew", "Чекаємо іншу бригаду", "ממתינים לצוות אחר"),
    "r4" to arrayOf("Согласование", "Approval", "Погодження", "אישור"),
    "r5" to arrayOf("Другое", "Other", "Інше", "אחר"),
    "t0" to arrayOf("До начала", "Before start", "До початку", "לפני ההתחלה"),
    "t1" to arrayOf("Во время", "During", "Під час", "במהלך"),
    "t2" to arrayOf("После", "After", "Після", "אחרי"),
)

object L {
    val codes = listOf("ru", "en", "uk", "he")
    val names = listOf("Русский", "English", "Українська", "עברית")

    var lang by mutableStateOf("ru")
        private set

    val index: Int get() = codes.indexOf(lang).coerceAtLeast(0)
    val rtl: Boolean get() = lang == "he"

    fun load(ctx: Context) {
        lang = ctx.getSharedPreferences("montazh", Context.MODE_PRIVATE)
            .getString("lang", "ru") ?: "ru"
    }

    fun set(ctx: Context, code: String) {
        lang = code
        ctx.getSharedPreferences("montazh", Context.MODE_PRIVATE)
            .edit().putString("lang", code).apply()
    }

    fun t(key: String): String = T[key]?.getOrNull(index) ?: key
}

fun statusName(i: Int) = L.t("st$i")
fun matName(i: Int) = L.t("m$i")
fun reasonName(i: Int) = if (i in 0..5) L.t("r$i") else L.t("no_reason")
fun tagName(i: Int) = L.t("t$i")
fun stageName(i: Int) = L.t("g$i")
fun visitKind(i: Int) = L.t("v$i")
fun docKind(i: Int) = L.t("d$i")
