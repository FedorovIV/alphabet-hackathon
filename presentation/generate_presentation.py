from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_AUTO_SHAPE_TYPE
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.util import Inches, Pt


OUTPUT = Path(__file__).with_name("Alphabet_Artwell_MVP.pptx")
SCREENSHOT = Path(__file__).resolve().parents[1] / "description" / "app-screenshot.png"

BG = RGBColor(245, 247, 250)
NAVY = RGBColor(17, 35, 62)
BLUE = RGBColor(38, 92, 154)
ACCENT = RGBColor(217, 122, 32)
TEXT = RGBColor(35, 39, 47)
MUTED = RGBColor(95, 103, 118)
WHITE = RGBColor(255, 255, 255)
PALE = RGBColor(230, 236, 244)
GREEN = RGBColor(42, 140, 94)
RED = RGBColor(175, 57, 52)


def set_background(slide, color=BG):
    fill = slide.background.fill
    fill.solid()
    fill.fore_color.rgb = color


def add_header(slide, title, subtitle=None):
    title_box = slide.shapes.add_textbox(Inches(0.7), Inches(0.45), Inches(8.4), Inches(0.8))
    text_frame = title_box.text_frame
    p = text_frame.paragraphs[0]
    run = p.add_run()
    run.text = title
    run.font.name = "Aptos Display"
    run.font.size = Pt(26)
    run.font.bold = True
    run.font.color.rgb = NAVY

    if subtitle:
        subtitle_box = slide.shapes.add_textbox(Inches(0.72), Inches(1.05), Inches(8.8), Inches(0.4))
        subtitle_frame = subtitle_box.text_frame
        paragraph = subtitle_frame.paragraphs[0]
        run = paragraph.add_run()
        run.text = subtitle
        run.font.name = "Aptos"
        run.font.size = Pt(11)
        run.font.color.rgb = MUTED

    line = slide.shapes.add_shape(
        MSO_AUTO_SHAPE_TYPE.RECTANGLE,
        Inches(0.7),
        Inches(1.38),
        Inches(11.9),
        Inches(0.06),
    )
    line.fill.solid()
    line.fill.fore_color.rgb = ACCENT
    line.line.fill.background()


def add_bullet_box(slide, items, left=0.85, top=1.8, width=11.2, height=4.8, font_size=20):
    box = slide.shapes.add_textbox(Inches(left), Inches(top), Inches(width), Inches(height))
    frame = box.text_frame
    frame.word_wrap = True
    frame.margin_left = 0
    frame.margin_right = 0
    frame.margin_top = 0
    frame.margin_bottom = 0
    first = True
    for item in items:
        paragraph = frame.paragraphs[0] if first else frame.add_paragraph()
        first = False
        paragraph.text = item
        paragraph.level = 0
        paragraph.font.name = "Aptos"
        paragraph.font.size = Pt(font_size)
        paragraph.font.color.rgb = TEXT
        paragraph.space_after = Pt(11)
        paragraph.bullet = True


def add_title_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide, NAVY)

    accent = slide.shapes.add_shape(
        MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
        Inches(0.9),
        Inches(0.9),
        Inches(2.5),
        Inches(0.5),
    )
    accent.fill.solid()
    accent.fill.fore_color.rgb = ACCENT
    accent.line.fill.background()
    tf = accent.text_frame
    tf.vertical_anchor = MSO_ANCHOR.MIDDLE
    p = tf.paragraphs[0]
    p.alignment = PP_ALIGN.CENTER
    r = p.add_run()
    r.text = "Команда Alphabet"
    r.font.name = "Aptos"
    r.font.size = Pt(16)
    r.font.bold = True
    r.font.color.rgb = WHITE

    title_box = slide.shapes.add_textbox(Inches(0.95), Inches(1.8), Inches(8.8), Inches(1.7))
    frame = title_box.text_frame
    p = frame.paragraphs[0]
    r = p.add_run()
    r.text = "MVP веб-сервиса\nдля работы со строительными XML"
    r.font.name = "Aptos Display"
    r.font.size = Pt(28)
    r.font.bold = True
    r.font.color.rgb = WHITE

    subtitle_box = slide.shapes.add_textbox(Inches(0.98), Inches(3.7), Inches(7.4), Inches(1.1))
    sp = subtitle_box.text_frame.paragraphs[0]
    sr = sp.add_run()
    sr.text = (
        "Загрузка, автоопределение XSD,\n"
        "версионность и аудит для кейса Artwell"
    )
    sr.font.name = "Aptos"
    sr.font.size = Pt(16)
    sr.font.color.rgb = RGBColor(224, 229, 237)

    member_box = slide.shapes.add_shape(
        MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
        Inches(8.7),
        Inches(1.5),
        Inches(3.7),
        Inches(3.9),
    )
    member_box.fill.solid()
    member_box.fill.fore_color.rgb = RGBColor(27, 48, 79)
    member_box.line.color.rgb = RGBColor(77, 109, 151)

    frame = member_box.text_frame
    frame.word_wrap = True
    p = frame.paragraphs[0]
    r = p.add_run()
    r.text = "Состав команды"
    r.font.name = "Aptos"
    r.font.size = Pt(16)
    r.font.bold = True
    r.font.color.rgb = WHITE
    for name in [
        "Минахметова Камила",
        "Федоров Илья",
        "Александр Зайцев",
        "Шпилевская Ксения",
    ]:
        p = frame.add_paragraph()
        p.text = name
        p.font.name = "Aptos"
        p.font.size = Pt(15)
        p.font.color.rgb = WHITE
        p.space_before = Pt(6)

    footer = slide.shapes.add_textbox(Inches(0.95), Inches(6.55), Inches(5.4), Inches(0.35))
    fp = footer.text_frame.paragraphs[0]
    fr = fp.add_run()
    fr.text = "Хакатон, 2026"
    fr.font.name = "Aptos"
    fr.font.size = Pt(11)
    fr.font.color.rgb = RGBColor(196, 205, 219)


def add_problem_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Проблема и бизнес-контекст", "Что требовалось от MVP для Artwell")
    add_bullet_box(
        slide,
        [
            "Строительные XML-документы постепенно переходят в электронный контур, но обработка часто остаётся ручной.",
            "Ручная проверка приводит к ошибкам в данных, задержкам согласования и потере прозрачной истории изменений.",
            "Подрядчику нужен простой канал загрузки документа, заказчику — быстрый контроль статуса и версии.",
            "Цель MVP: автоматизировать приём, базовую проверку, хранение и просмотр строительной документации.",
        ],
        top=1.8,
        height=4.9,
    )


def add_solution_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Что делает решение", "Фактически реализованный пользовательский сценарий")
    add_bullet_box(
        slide,
        [
            "Принимает XML через web-интерфейс и проверяет, что загружается именно `.xml` файл.",
            "Выполняет XSD-валидацию и автоматически выбирает схему по `xsi:schemaLocation` или `xmlns`.",
            "Поддерживает legacy XML без namespace через встроенную demo-схему.",
            "Парсит ключевые поля: номер документа, дату, объект строительства и участников.",
            "Сохраняет метаданные в PostgreSQL, а оригинальный XML — в отдельное файловое хранилище.",
            "Даёт пользователю встроенные XML-примеры и показывает документы, версии и аудит в одном dashboard.",
        ],
        top=1.8,
        height=5.0,
    )


def add_architecture_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Архитектура решения", "Контейнерная схема и поток данных")

    boxes = [
        (Inches(0.85), Inches(2.0), Inches(2.2), Inches(1.15), BLUE, "Frontend\nAngular 21 + PrimeNG"),
        (Inches(3.55), Inches(2.0), Inches(2.3), Inches(1.15), NAVY, "Backend\nSpring Boot 3.5"),
        (Inches(6.4), Inches(1.55), Inches(2.35), Inches(1.1), ACCENT, "PostgreSQL 16\nFlyway"),
        (Inches(6.4), Inches(2.95), Inches(2.35), Inches(1.1), GREEN, "XML + XSD\nStorage & docs/xsd"),
        (Inches(9.3), Inches(2.0), Inches(2.45), Inches(1.15), RGBColor(120, 87, 171), "Audit + Versions\nСобытия и история"),
    ]
    for left, top, width, height, color, text in boxes:
        shape = slide.shapes.add_shape(MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE, left, top, width, height)
        shape.fill.solid()
        shape.fill.fore_color.rgb = color
        shape.line.fill.background()
        frame = shape.text_frame
        frame.vertical_anchor = MSO_ANCHOR.MIDDLE
        p = frame.paragraphs[0]
        p.alignment = PP_ALIGN.CENTER
        r = p.add_run()
        r.text = text
        r.font.name = "Aptos"
        r.font.size = Pt(16)
        r.font.bold = True
        r.font.color.rgb = WHITE

    for x in [3.05, 5.9, 8.85]:
        arrow = slide.shapes.add_shape(
            MSO_AUTO_SHAPE_TYPE.CHEVRON,
            Inches(x),
            Inches(2.32),
            Inches(0.35),
            Inches(0.5),
        )
        arrow.fill.solid()
        arrow.fill.fore_color.rgb = RGBColor(156, 167, 183)
        arrow.line.fill.background()

    note = slide.shapes.add_textbox(Inches(0.9), Inches(4.65), Inches(11.1), Inches(1.35))
    frame = note.text_frame
    frame.word_wrap = True
    p = frame.paragraphs[0]
    p.text = (
        "Запуск выполняется одной командой через docker compose. "
        "Frontend работает как единая точка входа, backend отвечает за валидацию, "
        "автовыбор схемы, парсинг, версионность и аудит, PostgreSQL хранит метаданные, "
        "а локальные каталоги — исходные XML и офлайн-комплекты XSD."
    )
    p.font.name = "Aptos"
    p.font.size = Pt(17)
    p.font.color.rgb = TEXT


def add_engineering_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Ключевые инженерные решения", "Почему MVP получился прагматичным")
    add_bullet_box(
        slide,
        [
            "Версионность строится по `document_number`: повторная загрузка создаёт `v2`, `v3` и далее.",
            "Логический документ отделён от физической версии, поэтому карточка и история не смешиваются.",
            "Валидация выбирает схему по `schemaLocation` или `xmlns`, а затем кэширует найденные XSD.",
            "Поддерживаются namespaced XML и fallback на legacy-схему для старых demo-файлов.",
            "Участники хранятся в `participants_json`: это ускоряет разработку и сохраняет вложенные данные.",
            "Аудит покрывает загрузку, новую версию, просмотр карточки, скачивание XML и ошибки валидации.",
            "XSD-комплекты лежат локально, поэтому валидация не зависит от внешних ресурсов.",
        ],
        top=1.72,
        height=5.2,
        font_size=18,
    )


def add_demo_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Демо-сценарий", "Как решение показывать на защите")

    steps = [
        ("1", "Открыть popup `Выбрать из имеющихся` и загрузить `valid-document-v1.xml`."),
        ("2", "Увидеть успешную XSD-валидацию и создание версии `v1`."),
        ("3", "Открыть карточку документа и проверить список участников."),
        ("4", "Загрузить `valid-document-v2.xml` с тем же номером и получить `v2`."),
        ("5", "Показать загрузку namespaced XML с автоматическим выбором схемы."),
        ("6", "Скачать исходный XML и показать ленту аудита."),
        ("7", "Загрузить `invalid-document.xml` и показать контролируемую ошибку."),
    ]

    start_y = 1.85
    for index, (num, text) in enumerate(steps):
        y = start_y + index * 0.6
        circle = slide.shapes.add_shape(
            MSO_AUTO_SHAPE_TYPE.OVAL,
            Inches(0.95),
            Inches(y),
            Inches(0.42),
            Inches(0.42),
        )
        circle.fill.solid()
        circle.fill.fore_color.rgb = ACCENT
        circle.line.fill.background()
        frame = circle.text_frame
        frame.vertical_anchor = MSO_ANCHOR.MIDDLE
        p = frame.paragraphs[0]
        p.alignment = PP_ALIGN.CENTER
        r = p.add_run()
        r.text = num
        r.font.name = "Aptos"
        r.font.bold = True
        r.font.size = Pt(14)
        r.font.color.rgb = WHITE

        box = slide.shapes.add_shape(
            MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
            Inches(1.55),
            Inches(y - 0.04),
            Inches(10.3),
            Inches(0.48),
        )
        box.fill.solid()
        box.fill.fore_color.rgb = WHITE
        box.line.color.rgb = PALE
        tf = box.text_frame
        tf.vertical_anchor = MSO_ANCHOR.MIDDLE
        p = tf.paragraphs[0]
        r = p.add_run()
        r.text = text
        r.font.name = "Aptos"
        r.font.size = Pt(16)
        r.font.color.rgb = TEXT


def add_ui_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Интерфейс пользователя", "Единый dashboard для demo-flow и встроенных примеров")

    if SCREENSHOT.exists():
        frame = slide.shapes.add_shape(
            MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
            Inches(0.85),
            Inches(1.7),
            Inches(8.3),
            Inches(4.9),
        )
        frame.fill.solid()
        frame.fill.fore_color.rgb = WHITE
        frame.line.color.rgb = PALE
        slide.shapes.add_picture(str(SCREENSHOT), Inches(1.0), Inches(1.88), width=Inches(8.0))
    else:
        fallback = slide.shapes.add_shape(
            MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
            Inches(0.85),
            Inches(1.7),
            Inches(8.3),
            Inches(4.9),
        )
        fallback.fill.solid()
        fallback.fill.fore_color.rgb = WHITE
        fallback.line.color.rgb = PALE
        tf = fallback.text_frame
        p = tf.paragraphs[0]
        r = p.add_run()
        r.text = "Скриншот интерфейса недоступен"
        r.font.name = "Aptos"
        r.font.size = Pt(18)
        r.font.color.rgb = MUTED

    note = slide.shapes.add_shape(
        MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
        Inches(9.45),
        Inches(1.8),
        Inches(2.85),
        Inches(4.65),
    )
    note.fill.solid()
    note.fill.fore_color.rgb = WHITE
    note.line.color.rgb = PALE
    frame = note.text_frame
    p = frame.paragraphs[0]
    r = p.add_run()
    r.text = "Что видно на экране"
    r.font.name = "Aptos"
    r.font.size = Pt(17)
    r.font.bold = True
    r.font.color.rgb = NAVY

    for line in [
        "контекст пользователя и роль",
        "метрики состояния MVP",
        "блок загрузки XML",
        "popup встроенных XML-примеров",
        "список документов",
        "карточка и версии",
        "лента аудита",
    ]:
        p = frame.add_paragraph()
        p.text = line
        p.bullet = True
        p.font.name = "Aptos"
        p.font.size = Pt(15)
        p.font.color.rgb = TEXT
        p.space_before = Pt(5)


def add_validation_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Что подтверждено по коду", "Факты, на которые можно опираться на защите")

    left_panel = slide.shapes.add_shape(
        MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
        Inches(0.85),
        Inches(1.85),
        Inches(5.6),
        Inches(3.95),
    )
    left_panel.fill.solid()
    left_panel.fill.fore_color.rgb = WHITE
    left_panel.line.color.rgb = PALE
    frame = left_panel.text_frame
    p = frame.paragraphs[0]
    r = p.add_run()
    r.text = "Покрытые сценарии"
    r.font.name = "Aptos"
    r.font.size = Pt(17)
    r.font.bold = True
    r.font.color.rgb = NAVY
    for line in [
        "XSD-валидация позитивного и негативного XML",
        "автовыбор схемы по `schemaLocation` и `xmlns`",
        "поддержка namespaced XML",
        "Парсинг номера, даты, объекта и участников",
        "Создание нового документа",
        "Создание новой версии при совпадении номера",
        "Аудит действий и скачивание XML",
        "Список встроенных XML-примеров",
    ]:
        p = frame.add_paragraph()
        p.text = line
        p.bullet = True
        p.font.name = "Aptos"
        p.font.size = Pt(15)
        p.font.color.rgb = TEXT
        p.space_before = Pt(5)

    right_panel = slide.shapes.add_shape(
        MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
        Inches(6.75),
        Inches(1.85),
        Inches(5.1),
        Inches(3.95),
    )
    right_panel.fill.solid()
    right_panel.fill.fore_color.rgb = WHITE
    right_panel.line.color.rgb = PALE
    frame = right_panel.text_frame
    p = frame.paragraphs[0]
    r = p.add_run()
    r.text = "Состояние проверки"
    r.font.name = "Aptos"
    r.font.size = Pt(17)
    r.font.bold = True
    r.font.color.rgb = NAVY

    facts = [
        ("Backend tests", "14/14, `docker run ... mvn test`", GREEN),
        ("Frontend build", "успешно, production bundle собран", GREEN),
        ("Integration tests", "7 сценариев API и файлового flow", GREEN),
        ("Docker entrypoint", "есть `docker-compose.yml` для полного стенда", BLUE),
    ]
    for label, status, color in facts:
        p = frame.add_paragraph()
        p.text = f"{label}: {status}"
        p.bullet = True
        p.font.name = "Aptos"
        p.font.size = Pt(14)
        p.font.color.rgb = color if label != "Docker entrypoint" else TEXT
        p.space_before = Pt(6)


def add_limits_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Ограничения MVP", "Важно показать зрелую оценку решения")
    add_bullet_box(
        slide,
        [
            "Решение ещё не покрывает полный каталог XML-документов Минстроя.",
            "Для namespaced документов офлайн-комплекты XSD нужно заранее подготовить в `docs/xsd`.",
            "Роли пользователя передаются через заголовки, без полноценной авторизации и разграничения по объектам.",
            "Парсер ключевых полей всё ещё привязан к структуре `ConstructionDocument`.",
        ],
        top=1.8,
        height=4.9,
    )


def add_roadmap_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide)
    add_header(slide, "Следующий этап развития", "Что нужно для превращения MVP в продуктовый модуль")
    add_bullet_box(
        slide,
        [
            "Подключить больше реальных XSD-схем Минстроя и расширить каталог поддерживаемых документов.",
            "Добавить бизнес-валидацию, справочники объектов и поиск соответствия по данным контура.",
            "Реализовать нормальную авторизацию, роли и доступ по объектам строительства.",
            "Вынести обработку файлов в асинхронный pipeline и добавить уведомления о статусе.",
            "Расширить UI фильтрами, поиском и журналом изменений по каждому объекту.",
        ],
        top=1.8,
        height=5.0,
    )


def add_summary_slide(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    set_background(slide, NAVY)

    title_box = slide.shapes.add_textbox(Inches(0.9), Inches(1.1), Inches(8.7), Inches(0.9))
    p = title_box.text_frame.paragraphs[0]
    r = p.add_run()
    r.text = "Итог"
    r.font.name = "Aptos Display"
    r.font.size = Pt(28)
    r.font.bold = True
    r.font.color.rgb = WHITE

    summary = slide.shapes.add_textbox(Inches(0.95), Inches(2.05), Inches(7.6), Inches(2.9))
    frame = summary.text_frame
    lines = [
        "Команда собрала рабочий end-to-end MVP под формат хакатона.",
        "Решение уже закрывает базовый сценарий: загрузка, проверка, автоопределение схемы, хранение, версии и аудит.",
        "Встроенные XML-примеры делают демо быстрым и воспроизводимым без ручной подготовки файлов.",
        "Архитектура разделена на UI, API, БД и файловое хранилище, поэтому её можно масштабировать дальше.",
    ]
    for idx, line in enumerate(lines):
        p = frame.paragraphs[0] if idx == 0 else frame.add_paragraph()
        p.text = line
        p.bullet = True
        p.font.name = "Aptos"
        p.font.size = Pt(18)
        p.font.color.rgb = WHITE
        p.space_after = Pt(10)

    thanks = slide.shapes.add_shape(
        MSO_AUTO_SHAPE_TYPE.ROUNDED_RECTANGLE,
        Inches(8.85),
        Inches(1.55),
        Inches(3.3),
        Inches(3.1),
    )
    thanks.fill.solid()
    thanks.fill.fore_color.rgb = RGBColor(27, 48, 79)
    thanks.line.color.rgb = RGBColor(77, 109, 151)
    frame = thanks.text_frame
    frame.vertical_anchor = MSO_ANCHOR.MIDDLE
    p = frame.paragraphs[0]
    p.alignment = PP_ALIGN.CENTER
    r = p.add_run()
    r.text = "Спасибо\nза внимание"
    r.font.name = "Aptos Display"
    r.font.size = Pt(24)
    r.font.bold = True
    r.font.color.rgb = WHITE

    footer = slide.shapes.add_textbox(Inches(0.95), Inches(6.55), Inches(5.8), Inches(0.35))
    p = footer.text_frame.paragraphs[0]
    r = p.add_run()
    r.text = "Alphabet • Artwell XML MVP"
    r.font.name = "Aptos"
    r.font.size = Pt(11)
    r.font.color.rgb = RGBColor(196, 205, 219)


def build():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)

    add_title_slide(prs)
    add_problem_slide(prs)
    add_solution_slide(prs)
    add_architecture_slide(prs)
    add_engineering_slide(prs)
    add_ui_slide(prs)
    add_demo_slide(prs)
    add_validation_slide(prs)
    add_limits_slide(prs)
    add_roadmap_slide(prs)
    add_summary_slide(prs)

    prs.save(OUTPUT)
    print(f"Saved presentation to: {OUTPUT}")


if __name__ == "__main__":
    build()
