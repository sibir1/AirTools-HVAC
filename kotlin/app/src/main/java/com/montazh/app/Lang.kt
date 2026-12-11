package com.montazh.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Порядок переводов в каждой строке: ru, en, uk, he. */
private val T: Map<String, Array<String>> = mapOf(
    // разделы
    "today" to arrayOf("Сегодня", "Today", "Сьогодні", "היום"),
    "projects" to arrayOf("Проекты", "Projects", "Проєкти", "פרויקטים"),
    "calendar" to arrayOf("Календарь", "Calendar", "Календар", "יומן"),
    "clients" to arrayOf("Клиенты", "Clients", "Клієнти", "לקוחות"),

    // общее
    "back" to arrayOf("Назад", "Back", "Назад", "חזרה"),
    "home" to arrayOf("Главная", "Home", "Головна", "ראשי"),
    "brand_sub" to arrayOf("Учёт объектов и выездов", "Jobs and site visits", "Облік об'єктів і виїздів", "ניהול פרויקטים וביקורים"),
    "app_name" to arrayOf("Air Tools", "Air Tools", "Air Tools", "Air Tools"),
    "tagline" to arrayOf("Учёт проектов, календарь\nи планирование работ", "Projects, calendar\nand work planning", "Облік проєктів, календар\nі планування робіт", "ניהול פרויקטים, יומן\nותכנון עבודות"),
    "made_by" to arrayOf("Разработано Denis Air Tech", "Made by Denis Air Tech", "Розроблено Denis Air Tech", "פותח על ידי Denis Air Tech"),
    "version_line" to arrayOf("Версия %1 · © 2026 · Все права защищены", "Version %1 · © 2026 · All rights reserved", "Версія %1 · © 2026 · Усі права захищені", "גרסה %1 · © 2026 · כל הזכויות שמורות"),
    "tile_cal_sub" to arrayOf("Сегодня визитов: %1", "Visits today: %1", "Сьогодні візитів: %1", "ביקורים היום: %1"),
    "tile_proj_sub" to arrayOf("В работе: %1", "In progress: %1", "В роботі: %1", "בעבודה: %1"),
    "tile_new" to arrayOf("Новый проект", "New project", "Новий проєкт", "פרויקט חדש"),
    "tile_new_sub" to arrayOf("Создать", "Create", "Створити", "יצירה"),
    "tile_mat_sub" to arrayOf("Привезти: %1", "To bring: %1", "Привезти: %1", "להביא: %1"),
    "tile_set_sub" to arrayOf("Язык и данные", "Language and data", "Мова і дані", "שפה ונתונים"),
    "bring_title" to arrayOf("Что привезти", "What to bring", "Що привезти", "מה להביא"),
    "bring_hint" to arrayOf("Невзятые материалы по проектам в работе. Отметьте галочкой, что взяли.", "Materials not yet taken for active projects. Tick what you took.", "Не взяті матеріали за проєктами в роботі. Позначте, що взяли.", "חומרים שטרם נלקחו לפרויקטים פעילים. סמנו מה נלקח."),
    "nothing_to_bring" to arrayOf("Всё взято — привозить нечего", "Everything is taken", "Усе взято — привозити нічого", "הכול נלקח"),
    "for_date" to arrayOf("на %1", "for %1", "на %1", "ל־%1"),
    "now_visit" to arrayOf("Сейчас", "Now", "Зараз", "עכשיו"),
    "next_today" to arrayOf("Следующий", "Next", "Наступний", "הבא"),
    "no_visits_today" to arrayOf("Сегодня выездов нет", "No visits today", "Сьогодні виїздів немає", "אין ביקורים היום"),
    "visit_report" to arrayOf("Отчёт о сделанной работе", "Work report", "Звіт про виконану роботу", "דוח עבודה שבוצעה"),
    "schedule_visit" to arrayOf("Назначить выезд", "Schedule a visit", "Призначити виїзд", "קביעת ביקור"),
    "later_today" to arrayOf("Дальше сегодня", "Later today", "Далі сьогодні", "בהמשך היום"),
    "need_report" to arrayOf("Нужен отчёт", "Report needed", "Потрібен звіт", "חסר דוח"),
    "cal_sub" to arrayOf("Сегодня %1 · завтра %2", "Today %1 · tomorrow %2", "Сьогодні %1 · завтра %2", "היום %1 · מחר %2"),
    "proj_sub" to arrayOf("В работе %1 · не начато %2", "In progress %1 · not started %2", "В роботі %1 · не почато %2", "בעבודה %1 · טרם התחיל %2"),
    "cli_sub" to arrayOf("Клиентов: %1", "Clients: %1", "Клієнтів: %1", "לקוחות: %1"),
    "not_scheduled" to arrayOf("Выезд не назначен", "No visit scheduled", "Виїзд не призначено", "לא נקבע ביקור"),
    "client_card" to arrayOf("Клиент", "Client", "Клієнт", "לקוח"),
    "short_name" to arrayOf("Короткое имя проекта (необязательно)", "Short project name (optional)", "Коротка назва проєкту (необов'язково)", "שם קצר לפרויקט (לא חובה)"),
    "short_name_hint" to arrayOf("Например: салон и 2 спальни", "E.g. living room and 2 bedrooms", "Наприклад: вітальня і 2 спальні", "לדוגמה: סלון ו-2 חדרי שינה"),
    "photos_n" to arrayOf("Снимков: %1", "Photos: %1", "Знімків: %1", "תמונות: %1"),
    "visits_n" to arrayOf("Выездов: %1", "Visits: %1", "Виїздів: %1", "ביקורים: %1"),
    "files_n" to arrayOf("Файлов: %1", "Files: %1", "Файлів: %1", "קבצים: %1"),
    "items_n" to arrayOf("Позиций: %1", "Items: %1", "Позицій: %1", "פריטים: %1"),
    "kpi_visits" to arrayOf("выезды", "visits", "виїзди", "ביקורים"),
    "kpi_active" to arrayOf("в работе", "active", "в роботі", "בעבודה"),
    "kpi_bring" to arrayOf("привезти", "to bring", "привезти", "להביא"),
    "kpi_noreport" to arrayOf("без отчёта", "no report", "без звіту", "ללא דוח"),
    "not_closed" to arrayOf("Не закрыт", "Not closed", "Не закрито", "לא נסגר"),
    "cal_month" to arrayOf("Месяц", "Month", "Місяць", "חודש"),
    "cal_week" to arrayOf("Неделя", "Week", "Тиждень", "שבוע"),
    "cal_day" to arrayOf("День", "Day", "День", "יום"),
    "n_visits" to arrayOf("Выездов: %1", "Visits: %1", "Виїздів: %1", "%1 ביקורים"),
    "settings" to arrayOf("Настройки", "Settings", "Налаштування", "הגדרות"),
    "material_taken" to arrayOf("Взято", "Taken", "Взято", "נלקח"),
    "photos_view_hint" to arrayOf("Фото добавляются в отчёте о выезде", "Photos are added in the visit report", "Фото додаються у звіті про виїзд", "תמונות מוסיפים בדוח הביקור"),
    "next_visit_line" to arrayOf("Следующий визит", "Next visit", "Наступний візит", "הביקור הבא"),
    "no_visit_planned" to arrayOf("Визит не запланирован", "No visit planned", "Візит не заплановано", "לא תוכנן ביקור"),
    "plan_visit" to arrayOf("Запланировать", "Schedule", "Запланувати", "לתזמן"),
    "done_today" to arrayOf("Сделано сегодня", "Done today", "Зроблено сьогодні", "בוצע היום"),
    "done_in_visit" to arrayOf("Сделано", "Done", "Зроблено", "בוצע"),
    "add_done" to arrayOf("Добавить сделанное", "Add something done", "Додати зроблене", "הוספת עבודה שבוצעה"),
    "nothing_marked" to arrayOf("Отметьте сделанное галочкой в «Задачах по объекту» или добавьте ниже", "Tick done items in Site tasks or add them below", "Позначте зроблене в «Завданнях по об'єкту» або додайте нижче", "סמנו מה בוצע ב'משימות באתר' או הוסיפו למטה"),
    "pick_time_for" to arrayOf("Выберите время визита: %1", "Pick a time for the visit: %1", "Оберіть час візиту: %1", "בחרו שעה לביקור: %1"),
    "pick_time" to arrayOf("Нажмите на свободное время в календаре", "Tap a free time in the calendar", "Натисніть на вільний час у календарі", "הקישו על שעה פנויה ביומן"),
    "pick_new_time_for" to arrayOf("Выберите новое время: %1", "Pick a new time: %1", "Оберіть новий час: %1", "בחרו שעה חדשה: %1"),
    "menu" to arrayOf("Меню", "Menu", "Меню", "תפריט"),
    "language" to arrayOf("Язык", "Language", "Мова", "שפה"),
    "save" to arrayOf("Сохранить", "Save", "Зберегти", "שמירה"),
    "cancel" to arrayOf("Отмена", "Cancel", "Скасувати", "ביטול"),
    "delete" to arrayOf("Удалить", "Delete", "Видалити", "מחיקה"),
    "edit" to arrayOf("Изменить", "Edit", "Змінити", "עריכה"),
    "add" to arrayOf("Добавить", "Add", "Додати", "הוספה"),
    "search" to arrayOf("Поиск", "Search", "Пошук", "חיפוש"),
    "yes" to arrayOf("Да", "Yes", "Так", "כן"),
    "no" to arrayOf("Нет", "No", "Ні", "לא"),
    "close" to arrayOf("Закрыть", "Close", "Закрити", "סגירה"),
    "ok" to arrayOf("Понятно", "Got it", "Зрозуміло", "הבנתי"),
    "all" to arrayOf("Все", "All", "Усі", "הכל"),
    "reset" to arrayOf("Сбросить", "Reset", "Скинути", "איפוס"),
    "none" to arrayOf("нет", "none", "немає", "אין"),
    "nothing_found" to arrayOf("Ничего не найдено", "Nothing found", "Нічого не знайдено", "לא נמצא דבר"),
    "loading_file" to arrayOf("Файл загружается…", "Loading the file…", "Файл завантажується…", "הקובץ נטען…"),
    "loading_photo" to arrayOf("Фото сохраняется…", "Saving the photo…", "Фото зберігається…", "התמונה נשמרת…"),
    "file_error" to arrayOf("Не удалось сохранить файл. Попробуйте ещё раз", "Could not save the file. Try again", "Не вдалося зберегти файл. Спробуйте ще раз", "לא ניתן לשמור את הקובץ. נסו שוב"),
    "no_app" to arrayOf("Нет приложения, чтобы открыть", "No app to open this", "Немає застосунку, щоб відкрити", "אין אפליקציה לפתיחה"),
    "del_undone" to arrayOf("Отменить это будет нельзя.", "This cannot be undone.", "Скасувати це буде неможливо.", "לא ניתן לבטל פעולה זו."),
    "coming_soon" to arrayOf("Появится в следующей сборке", "Coming in the next build", "З’явиться в наступній збірці", "יגיע בגרסה הבאה"),

    // статусы проекта
    "ps0" to arrayOf("Не начат", "Not started", "Не розпочато", "לא התחיל"),
    "ps1" to arrayOf("В работе", "In progress", "У роботі", "בעבודה"),
    "ps2" to arrayOf("Завершён", "Completed", "Завершено", "הושלם"),
    "status" to arrayOf("Статус", "Status", "Статус", "סטטוס"),
    "active" to arrayOf("Активные", "Active", "Активні", "פעילים"),
    "more_fields" to arrayOf("Подъезд, этаж, тип, доступ", "Entrance, floor, type, access", "Під’їзд, поверх, тип, доступ", "כניסה, קומה, סוג, גישה"),
    "client_of" to arrayOf("Клиент", "Client", "Клієнт", "לקוח"),
    "open_client" to arrayOf("Карточка клиента", "Client card", "Картка клієнта", "כרטיס לקוח"),
    "reopen_q" to arrayOf("Вернуть задачу в работу?", "Reopen the task?", "Повернути задачу в роботу?", "להחזיר את המשימה לביצוע?"),
    "reopen" to arrayOf("Вернуть", "Reopen", "Повернути", "החזרה"),
    "done_at" to arrayOf("Выполнено", "Done", "Виконано", "בוצע"),
    "done_that_day" to arrayOf("Выполнено в этот день", "Done that day", "Виконано цього дня", "בוצע ביום זה"),
    "camera" to arrayOf("Камера", "Camera", "Камера", "מצלמה"),
    "gallery" to arrayOf("Галерея", "Gallery", "Галерея", "גלריה"),
    "show_done" to arrayOf("Показать выполненные", "Show done", "Показати виконані", "הצגת שבוצעו"),
    "hide_done" to arrayOf("Скрыть выполненные", "Hide done", "Сховати виконані", "הסתרת שבוצעו"),

    // клиент
    "client" to arrayOf("Клиент", "Client", "Клієнт", "לקוח"),
    "new_client" to arrayOf("Новый клиент", "New client", "Новий клієнт", "לקוח חדש"),
    "edit_client" to arrayOf("Данные клиента", "Client details", "Дані клієнта", "פרטי הלקוח"),
    "first_name" to arrayOf("Имя", "First name", "Ім’я", "שם פרטי"),
    "last_name" to arrayOf("Фамилия", "Last name", "Прізвище", "שם משפחה"),
    "phone" to arrayOf("Телефон", "Phone", "Телефон", "טלפון"),
    "email" to arrayOf("Почта", "Email", "Пошта", "דוא״ל"),
    "city" to arrayOf("Город", "City", "Місто", "עיר"),
    "street" to arrayOf("Улица", "Street", "Вулиця", "רחוב"),
    "house" to arrayOf("Дом", "House", "Будинок", "מס׳ בית"),
    "apt" to arrayOf("Квартира", "Apartment", "Квартира", "דירה"),
    "apt_short" to arrayOf("кв.", "apt.", "кв.", "דירה"),
    "entrance" to arrayOf("Подъезд", "Entrance", "Під’їзд", "כניסה"),
    "floor" to arrayOf("Этаж", "Floor", "Поверх", "קומה"),
    "note" to arrayOf("Заметка", "Note", "Нотатка", "הערה"),
    "choose_contact" to arrayOf("Из контактов телефона", "From phone contacts", "З контактів телефону", "מאנשי הקשר"),
    "no_contacts" to arrayOf("Нет доступа к контактам — заполните вручную", "No access to contacts — fill in manually", "Немає доступу до контактів — заповніть вручну", "אין גישה לאנשי הקשר — מלאו ידנית"),
    "choose_phone" to arrayOf("Какой номер сохранить?", "Which number to save?", "Який номер зберегти?", "איזה מספר לשמור?"),
    "dup_phone" to arrayOf("Уже есть клиент с этим номером", "A client with this number already exists", "Вже є клієнт з цим номером", "כבר קיים לקוח עם המספר הזה"),
    "dup_open" to arrayOf("Открыть его", "Open them", "Відкрити його", "פתיחה"),
    "dup_create" to arrayOf("Создать нового", "Create new", "Створити нового", "יצירת חדש"),
    "client_projects" to arrayOf("Проекты клиента", "Client projects", "Проєкти клієнта", "פרויקטים של הלקוח"),
    "no_clients" to arrayOf("Клиентов пока нет. Добавьте первого.", "No clients yet. Add the first one.", "Клієнтів поки немає. Додайте першого.", "עדיין אין לקוחות. הוסיפו את הראשון."),
    "enter_name" to arrayOf("Укажите имя или фамилию", "Enter a first or last name", "Вкажіть ім’я або прізвище", "הזינו שם פרטי או משפחה"),
    "search_clients" to arrayOf("Имя, фамилия или телефон", "Name or phone", "Ім’я, прізвище або телефон", "שם או טלפון"),
    "address" to arrayOf("Адрес", "Address", "Адреса", "כתובת"),
    "call" to arrayOf("Позвонить", "Call", "Подзвонити", "חיוג"),
    "whatsapp" to arrayOf("WhatsApp", "WhatsApp", "WhatsApp", "WhatsApp"),
    "waze" to arrayOf("Waze", "Waze", "Waze", "Waze"),
    "no_phone" to arrayOf("Телефон не указан", "No phone saved", "Телефон не вказано", "לא נשמר טלפון"),
    "no_email" to arrayOf("Почта не указана", "No email saved", "Пошту не вказано", "לא נשמר דוא״ל"),
    "no_address" to arrayOf("Адрес не указан", "No address saved", "Адресу не вказано", "לא נשמרה כתובת"),
    "del_client_q" to arrayOf("Удалить клиента вместе со всеми его проектами?", "Delete the client with all their projects?", "Видалити клієнта разом з усіма проєктами?", "למחוק את הלקוח עם כל הפרויקטים שלו?"),

    // проект
    "new_project" to arrayOf("Создать проект", "New project", "Створити проєкт", "פרויקט חדש"),
    "project" to arrayOf("Проект", "Project", "Проєкт", "פרויקט"),
    "edit_object" to arrayOf("Объект", "Site", "Об’єкт", "האתר"),
    "project_title" to arrayOf("Короткое имя проекта (необязательно)", "Short project name (optional)", "Коротка назва проєкту (необов'язково)", "שם קצר לפרויקט (לא חובה)"),
    "obj_type" to arrayOf("Тип объекта", "Site type", "Тип об’єкта", "סוג הנכס"),
    "ot0" to arrayOf("Квартира", "Apartment", "Квартира", "דירה"),
    "ot1" to arrayOf("Частный дом", "House", "Приватний будинок", "בית פרטי"),
    "ot2" to arrayOf("Офис", "Office", "Офіс", "משרד"),
    "ot3" to arrayOf("Магазин", "Shop", "Магазин", "חנות"),
    "ot4" to arrayOf("Другое", "Other", "Інше", "אחר"),
    "rooms_declared" to arrayOf("Комнат по заявке", "Rooms requested", "Кімнат за заявкою", "מס׳ חדרים"),
    "access" to arrayOf("Как попасть: код, ключи, парковка", "Access: code, keys, parking", "Як потрапити: код, ключі, паркування", "גישה: קוד, מפתחות, חניה"),
    "choose_client" to arrayOf("Для кого проект?", "Who is the project for?", "Для кого проєкт?", "עבור מי הפרויקט?"),
    "client_address_hint" to arrayOf("Адрес взят из карточки клиента. Если адрес проекта в другом месте, исправьте", "Address taken from the client card. If the project is somewhere else, change it", "Адресу взято з картки клієнта. Якщо адреса проєкту інша, виправте", "הכתובת נלקחה מכרטיס הלקוח. אם הפרויקט בכתובת אחרת, יש לתקן"),
    "enter_title_or_address" to arrayOf("Укажите адрес или название объекта", "Enter the site address or name", "Вкажіть адресу або назву об’єкта", "הזינו כתובת או שם לאתר"),
    "search_projects" to arrayOf("Клиент, название или адрес", "Client, name or address", "Клієнт, назва або адреса", "לקוח, שם או כתובת"),
    "filter_address" to arrayOf("Фильтр по адресу", "Address filter", "Фільтр за адресою", "סינון לפי כתובת"),
    "no_projects" to arrayOf("Проектов пока нет. Создайте первый.", "No projects yet. Create the first one.", "Проєктів поки немає. Створіть перший.", "עדיין אין פרויקטים. צרו את הראשון."),
    "next_visit" to arrayOf("Ближайший выезд", "Next visit", "Найближчий виїзд", "הביקור הבא"),
    "del_project" to arrayOf("Удалить проект", "Delete project", "Видалити проєкт", "מחיקת פרויקט"),
    "del_project_q" to arrayOf("Удалить проект со всеми фото и документами?", "Delete the project with all photos and documents?", "Видалити проєкт з усіма фото й документами?", "למחוק את הפרויקט עם כל התמונות והמסמכים?"),
    "record_visit" to arrayOf("Отчёт о сделанной работе", "Work report", "Звіт про виконану роботу", "דוח עבודה שבוצעה"),
    "schedule" to arrayOf("Назначить встречу", "Schedule", "Призначити зустріч", "קביעת פגישה"),
    "make_quote" to arrayOf("Составить смету", "Create a quote", "Скласти кошторис", "הכנת הצעת מחיר"),

    // разделы проекта
    "rooms" to arrayOf("Комнаты", "Rooms", "Кімнати", "חדרים"),
    "materials" to arrayOf("Материалы", "Materials", "Матеріали", "חומרים"),
    "journal" to arrayOf("Журнал", "Log", "Журнал", "יומן עבודה"),
    "photos" to arrayOf("Фото", "Photos", "Фото", "תמונות"),
    "documents" to arrayOf("Документы", "Documents", "Документи", "מסמכים"),
    "left_to_do" to arrayOf("Задачи по объекту", "Site tasks", "Завдання по об'єкту", "משימות באתר"),
    "to_bring" to arrayOf("Что привезти", "To bring", "Що привезти", "מה להביא"),

    // комнаты
    "add_room" to arrayOf("Добавить комнату", "Add room", "Додати кімнату", "הוספת חדר"),
    "room_name" to arrayOf("Название комнаты", "Room name", "Назва кімнати", "שם החדר"),
    "area" to arrayOf("Площадь, м²", "Area, m²", "Площа, м²", "שטח, מ״ר"),
    "m2" to arrayOf("м²", "m²", "м²", "מ״ר"),
    "rooms_total" to arrayOf("Всего замерено", "Measured total", "Усього заміряно", "סה״כ נמדד"),
    "rooms_unmeasured" to arrayOf("без замера", "not measured", "без заміру", "ללא מדידה"),
    "no_rooms" to arrayOf("Комнаты не добавлены", "No rooms added", "Кімнати не додані", "לא נוספו חדרים"),
    "r_salon" to arrayOf("Салон", "Living room", "Вітальня", "סלון"),
    "r_bed" to arrayOf("Спальня", "Bedroom", "Спальня", "חדר שינה"),
    "r_mamad" to arrayOf("МАМАД", "Safe room", "МАМАД", "ממ״ד"),
    "r_kitchen" to arrayOf("Кухня", "Kitchen", "Кухня", "מטבח"),
    "r_hall" to arrayOf("Коридор", "Hallway", "Коридор", "מסדרון"),
    "r_bath" to arrayOf("Ванная", "Bathroom", "Ванна", "חדר רחצה"),
    "r_other" to arrayOf("Своё название", "Custom name", "Своя назва", "שם אחר"),

    // задачи
    "add_task" to arrayOf("Добавить задачу", "Add task", "Додати задачу", "הוספת משימה"),
    "task_hint" to arrayOf("Новая задача", "New task", "Нове завдання", "משימה חדשה"),
    "no_tasks" to arrayOf("Открытых задач нет", "No open tasks", "Відкритих задач немає", "אין משימות פתוחות"),
    "done_tasks" to arrayOf("Выполнено", "Done", "Виконано", "בוצע"),

    // материалы
    "add_material" to arrayOf("Добавить материал", "Add material", "Додати матеріал", "הוספת חומר"),
    "material_name" to arrayOf("Название", "Name", "Назва", "שם"),
    "unit" to arrayOf("Единица", "Unit", "Одиниця", "יחידה"),
    "u_pcs" to arrayOf("шт.", "pcs", "шт.", "יח׳"),
    "u_m" to arrayOf("м", "m", "м", "מ׳"),
    "u_set" to arrayOf("комплект", "set", "комплект", "סט"),
    "required" to arrayOf("Нужно", "Needed", "Потрібно", "נדרש"),
    "delivered" to arrayOf("Привезено", "Delivered", "Привезено", "סופק"),
    "left" to arrayOf("Осталось", "Left", "Залишилось", "נותר"),
    "delivered_all" to arrayOf("Привезено всё", "All delivered", "Привезено все", "סופק הכל"),
    "deliver_part" to arrayOf("Привезли часть", "Partly delivered", "Привезли частину", "סופק חלקית"),
    "how_much" to arrayOf("Сколько привезли сейчас", "How much was delivered now", "Скільки привезли зараз", "כמה סופק עכשיו"),
    "all_brought" to arrayOf("Всё привезено", "Everything delivered", "Усе привезено", "הכל סופק"),
    "no_materials" to arrayOf("Материалов пока нет", "No materials yet", "Матеріалів поки немає", "עדיין אין חומרים"),
    "enter_material" to arrayOf("Укажите название", "Enter the name", "Вкажіть назву", "הזינו שם"),
    "enter_qty" to arrayOf("Укажите количество", "Enter the quantity", "Вкажіть кількість", "הזינו כמות"),

    // фото, документы, журнал
    "no_photos" to arrayOf("Фото пока нет", "No photos yet", "Фото поки немає", "עדיין אין תמונות"),
    "del_photo_q" to arrayOf("Удалить фото?", "Delete the photo?", "Видалити фото?", "למחוק את התמונה?"),
    "doc0" to arrayOf("Сметы", "Quotes", "Кошториси", "הצעות מחיר"),
    "doc1" to arrayOf("Чертежи", "Drawings", "Креслення", "שרטוטים"),
    "doc2" to arrayOf("Прочее", "Other", "Інше", "אחר"),
    "add_doc" to arrayOf("Добавить файл", "Add file", "Додати файл", "הוספת קובץ"),
    "add_doc_hint" to arrayOf("PDF или изображение", "PDF or image", "PDF або зображення", "PDF או תמונה"),
    "no_docs" to arrayOf("Документов пока нет", "No documents yet", "Документів поки немає", "עדיין אין מסמכים"),
    "del_file_q" to arrayOf("Удалить файл?", "Delete the file?", "Видалити файл?", "למחוק את הקובץ?"),
    "doc_title" to arrayOf("Название", "Title", "Назва", "שם"),
    "category" to arrayOf("Раздел", "Category", "Розділ", "קטגוריה"),
    "no_visits" to arrayOf("Посещений пока нет", "No visits yet", "Відвідувань поки немає", "עדיין אין ביקורים"),
    "did" to arrayOf("Что сделали", "What was done", "Що зробили", "מה נעשה"),

    // встречи и посещения
    "meeting" to arrayOf("Выезд", "Visit", "Виїзд", "ביקור"),
    "new_meeting" to arrayOf("Назначить выезд", "Schedule a visit", "Призначити виїзд", "קביעת ביקור"),
    "edit_meeting" to arrayOf("Перенести выезд", "Reschedule", "Перенести виїзд", "שינוי מועד"),
    "reschedule" to arrayOf("Перенести", "Reschedule", "Перенести", "שינוי מועד"),
    "cancel_meeting" to arrayOf("Отменить выезд", "Cancel visit", "Скасувати виїзд", "ביטול ביקור"),
    "cancel_meeting_q" to arrayOf("Отменить выезд? В календаре он останется отмеченным как отменённый.", "Cancel the visit? It stays in the calendar marked as cancelled.", "Скасувати виїзд? У календарі він залишиться позначеним як скасований.", "לבטל את הביקור? הוא יישאר ביומן מסומן כמבוטל."),
    "cancelled" to arrayOf("Отменена", "Cancelled", "Скасовано", "בוטלה"),
    "held" to arrayOf("Проведена", "Held", "Проведено", "התקיימה"),
    "planned" to arrayOf("Запланирована", "Planned", "Заплановано", "מתוכננת"),
    "date" to arrayOf("Дата", "Date", "Дата", "תאריך"),
    "start" to arrayOf("Начало", "Start", "Початок", "התחלה"),
    "end" to arrayOf("Конец", "End", "Кінець", "סיום"),
    "purpose" to arrayOf("Цель выезда", "Purpose", "Мета виїзду", "מטרת הביקור"),
    "p_measure" to arrayOf("Замер", "Measuring", "Замір", "מדידה"),
    "p_install" to arrayOf("Монтаж", "Installation", "Монтаж", "התקנה"),
    "p_finish" to arrayOf("Доделка", "Finishing", "Доробка", "השלמה"),
    "p_service" to arrayOf("Сервис", "Service", "Сервіс", "שירות"),
    "no_project" to arrayOf("Без проекта", "No project", "Без проєкту", "ללא פרויקט"),
    "pick_client" to arrayOf("Выберите клиента", "Choose a client", "Оберіть клієнта", "בחרו לקוח"),
    "overlap_title" to arrayOf("На это время уже назначен выезд", "Another visit is already scheduled at this time", "На цей час уже призначено виїзд", "כבר נקבע ביקור בשעה זו"),
    "save_anyway" to arrayOf("Всё равно сохранить", "Save anyway", "Все одно зберегти", "לשמור בכל זאת"),
    "other_time" to arrayOf("Выбрать другое время", "Pick another time", "Обрати інший час", "בחירת שעה אחרת"),
    "record_result" to arrayOf("Отчёт о сделанной работе", "Work report", "Звіт про виконану роботу", "דוח עבודה שבוצעה"),
    "open_result" to arrayOf("Открыть отчёт", "Open the report", "Відкрити звіт", "פתיחת הדוח"),
    "open_project" to arrayOf("Открыть проект", "Open project", "Відкрити проєкт", "פתיחת הפרויקט"),
    "go_today" to arrayOf("Сегодня", "Today", "Сьогодні", "היום"),
    "no_meetings_day" to arrayOf("На этот день выездов нет", "No visits this day", "На цей день виїздів немає", "אין ביקורים ביום זה"),
    "visit" to arrayOf("Отчёт о сделанной работе", "Work report", "Звіт про виконану роботу", "דוח עבודה שבוצעה"),
    "visit_date" to arrayOf("Когда были на объекте", "When you were on site", "Коли були на об’єкті", "מתי הייתם באתר"),
    "did_hint" to arrayOf("Что сделали сегодня", "What was done today", "Що зробили сьогодні", "מה נעשה היום"),
    "close_tasks" to arrayOf("Отметьте, что сделали из списка", "Tick what was done from the list", "Позначте, що зробили зі списку", "סמנו מה בוצע מהרשימה"),
    "new_tasks" to arrayOf("Задачи на следующий раз", "Tasks for next time", "Завдання на наступний раз", "משימות לפעם הבאה"),
    "room_opt" to arrayOf("Комната (необязательно)", "Room (optional)", "Кімната (необов’язково)", "חדר (לא חובה)"),
    "any_room" to arrayOf("Без комнаты", "No room", "Без кімнати", "ללא חדר"),
    "draft_restored" to arrayOf("Восстановлен незаконченный черновик", "Unfinished draft restored", "Відновлено незавершену чернетку", "טיוטה לא גמורה שוחזרה"),
    "next_meeting_q" to arrayOf("Назначить следующий выезд?", "Schedule the next visit?", "Призначити наступний виїзд?", "לקבוע את הביקור הבא?"),
    "choose_project_q" to arrayOf("К какому проекту относится выезд?", "Which project is this visit for?", "До якого проєкту належить виїзд?", "לאיזה פרויקט שייך הביקור?"),
    "create_project" to arrayOf("Создать новый проект", "Create a new project", "Створити новий проєкт", "יצירת פרויקט חדש"),
    "saving" to arrayOf("Сохраняется…", "Saving…", "Зберігається…", "שומר…"),
    "save_failed" to arrayOf("Не удалось сохранить. Всё введённое на месте — нажмите «Сохранить» ещё раз", "Could not save. Everything you entered is still here — tap Save again", "Не вдалося зберегти. Усе введене на місці — натисніть «Зберегти» ще раз", "השמירה נכשלה. כל מה שהוזן נשמר בטופס — הקישו שוב על שמירה"),
    "bad_end" to arrayOf("Окончание должно быть позже начала", "The end must be later than the start", "Закінчення має бути пізніше за початок", "שעת הסיום צריכה להיות אחרי שעת ההתחלה"),
    "done_count" to arrayOf("Выполнено", "Done", "Виконано", "בוצע"),
    "visit_saved" to arrayOf("Посещение записано", "Visit recorded", "Відвідування записано", "הביקור תועד"),
    "del_visit_q" to arrayOf("Удалить посещение вместе с его фото?", "Delete the visit with its photos?", "Видалити відвідування разом із фото?", "למחוק את הביקור עם התמונות?"),
    "reminder_title" to arrayOf("Через час встреча", "Meeting in one hour", "За годину зустріч", "פגישה בעוד שעה"),
    // сегодня и календарь
    "no_meetings_today" to arrayOf("Сегодня выездов нет", "No visits today", "Сьогодні виїздів немає", "אין ביקורים היום"),
    "upcoming" to arrayOf("Ближайшие", "Upcoming", "Найближчі", "בקרוב"),
    "overdue" to arrayOf("Не закрыты", "Not closed", "Не закриті", "לא נסגרו"),
    "calendar_soon" to arrayOf("Полноценный календарь со встречами и посещениями — в следующей сборке.", "The full calendar with meetings and visits comes in the next build.", "Повноцінний календар із зустрічами та відвідуваннями — у наступній збірці.", "היומן המלא עם פגישות וביקורים יגיע בגרסה הבאה."),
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

    /** Строка с подстановкой: %1, %2 … по порядку. */
    fun f(key: String, vararg args: Any): String {
        var r = t(key)
        args.forEachIndexed { i, a -> r = r.replace("%${i + 1}", a.toString()) }
        return r
    }
}

fun statusName(i: Int) = L.t("ps$i")
fun objTypeName(i: Int) = L.t("ot$i")
fun docCatName(i: Int) = L.t("doc$i")
