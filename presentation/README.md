# Presentation

В папке собраны материалы для защиты проекта команды `Alphabet`:

- `Alphabet_Artwell_MVP.pptx` — готовая презентация.
- `slides.md` — текстовая версия слайдов для быстрой правки.
- `generate_presentation.py` — генератор презентации в `pptx`.

Актуальные акценты презентации:

- автоматический выбор XSD по `xsi:schemaLocation` или `xmlns`;
- поддержка legacy XML без namespace;
- встроенные XML-примеры в интерфейсе;
- подтверждённый прогон backend-тестов через Docker и успешная сборка frontend.

Состав команды:

- Минахметова Камила
- Федоров Илья
- Александр Зайцев
- Шпилевская Ксения

Как пересобрать презентацию:

```powershell
python presentation\generate_presentation.py
```
