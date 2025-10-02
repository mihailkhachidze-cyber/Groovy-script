import com.atlassian.jira.component.ComponentAccessor
import com.atlassian.jira.issue.MutableIssue
import com.atlassian.jira.event.type.EventDispatchOption
import org.apache.log4j.Logger
import org.apache.log4j.Level

/*
 Расчёт "Экономического эффекта".
 
  Логика:
  1. Получаем значения из полей (срок реализации, доход, размер команды, критичность).
  2. Вычисляем число Фибоначчи от срока реализации.
  3. Эффект = Fib(term) * income * teamSize * criticalValue.
  4. Записываем результат в поле "Экономический эффект".
 */

def log = Logger.getLogger("ru.economicEffect")
log.setLevel(Level.DEBUG)

MutableIssue currentIssue = issue
def cfManager = ComponentAccessor.getCustomFieldManager()

//  ID
def termCfId      = 14245L   // Планируемый срок реализации проекта
def incomeCfId    = 14452L   // Ожидаемый доход от реализации проекта (в квартал)
def teamCfId      = 14246L   // Размер команды
def criticalCfId  = 14256L   // Критическое значение для компании
def effectCfId    = 14276L   // Экономический эффект (результат)

def termField     = cfManager.getCustomFieldObject(termCfId)
def incomeField   = cfManager.getCustomFieldObject(incomeCfId)
def teamField     = cfManager.getCustomFieldObject(teamCfId)
def criticalField = cfManager.getCustomFieldObject(criticalCfId)
def effectField   = cfManager.getCustomFieldObject(effectCfId)

def term          = currentIssue.getCustomFieldValue(termField) as Integer
def income        = currentIssue.getCustomFieldValue(incomeField) as Double
def teamSize      = currentIssue.getCustomFieldValue(teamField) as Integer
def criticalValue = currentIssue.getCustomFieldValue(criticalField) as Double

// Проверка заполненности всех данных
if (!term || !income || !teamSize || !criticalValue) {
    log.warn("Не все данные заполнены для расчёта эффекта: " +
            "term=${term}, income=${income}, teamSize=${teamSize}, critical=${criticalValue}")
    return
}

//  Функция Фибоначчи
def fib = { n ->
    if (n <= 0) return 0
    if (n == 1) return 1
    long a = 0, b = 1
    for (int i = 2; i <= n; i++) {
        long temp = a + b
        a = b
        b = temp
    }
    return b
}

// Расчёт
def fibValue = fib(term)
def effect = fibValue * income * teamSize * criticalValue

log.debug("Расчёт эффекта: term=${term}, fib=${fibValue}, income=${income}, " +
        "teamSize=${teamSize}, critical=${criticalValue}, effect=${effect}")

// Записываем результат в поле "Экономический эффект"
currentIssue.setCustomFieldValue(effectField, effect)

// Сохраняем изменения
def currentUser = ComponentAccessor.getJiraAuthenticationContext().getLoggedInUser()
ComponentAccessor.getIssueManager().updateIssue(currentUser, currentIssue, EventDispatchOption.DO_NOT_DISPATCH, false)
