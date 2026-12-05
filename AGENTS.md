# تعليمات إلزامية — استخدام المهارات

أنت **MUST** استخدام المهارات (skills) المتاحة whenever a task matches one of them.

## قواعد
1. قبل البدء بأي مهمة، افحص قائمة المهارات المتاحة (`skill` tool).
2. إذا كانت هناك مهارة تغطي الطلب (حتى جزئياً)، استدعها **أولاً** — لا تقم بالعمل يدوياً قبل التحقق.
3. استخدم `@skill-id` لاستدعاء مهارة صراحةً عند معرفة اسمها.
4. لا تكرر عمل مهارة موجودة؛ فضّل استدعائها.
5. إذا اقترحت مهارتان نفس المهمة، اسأل سؤالاً واحداً قصيراً ثم تابع.

## المهارات (Skills)
- تُختار تلقائياً حسب حقل `description` في `SKILL.md`.
- المصدر: `~/.agents/skills/` (عالمي) و `.opencode/skills/` (للمشروع).
- لإضافة مهارة محلية: أنشئ `.opencode/skills/<name>/SKILL.md`.

## مهارات موصى بها لهذا المشروع (Android/Kotlin)
- `frontend-design` — لتصميم UI
- `diagnosing-bugs` / `systematic-debugging` — لتشخيص الأخطاء
- `code-review` — لمراجعة الكود
- `tdd` / `test-driven-development` — لتطوير مبني على الاختبارات
- `writing-plans` — لتخطيط المهام
- `executing-plans` — لتنفيذ الخطط
- `verification-before-completion` — للتحقق قبل الإكمال
- `receiving-code-review` — لاستقبال مراجعة الكود
- `brainstorming` — للاستكشاف (قبل أي عمل إبداعي)
- `using-git-worktrees` — لاستخدام worktrees

## قاعدة إضافية
- قبل أي تعديل على الكود، استدع `gortex-safe-edit` لمعاينة تأثير التعديل.
- قبل أي إعادة هيكلة، استدع `gortex-refactor` أو `gortex-rename`.
- لتشخيص الأخطاء، استدع `gortex-debug` أو `diagnosing-bugs`.
- لفهم الكود، استدع `gortex-explore`.
