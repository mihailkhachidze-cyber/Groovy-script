package ru.mb.voting

import com.atlassian.jira.component.ComponentAccessor
import com.atlassian.jira.issue.MutableIssue
import com.atlassian.jira.user.ApplicationUser
import com.atlassian.jira.event.type.EventDispatchOption
import org.apache.log4j.Logger
import org.apache.log4j.Level

def log = Logger.getLogger("ru.mb.voting.AutoVotingTransition")
log.setLevel(Level.DEBUG)

// Текущая задача
MutableIssue currentIssue = issue

// Настройки 
def approversCfId = 11034        // ID поля "Согласующие лица"
def votingStartCfId = 14597      // Поле "Дата начала голосования"
def actionIdApproved = 41         // Переход в "Согласовано"
def actionIdRejected = 43         // Переход в "Отклонено"
def votingTimeoutHours = 4        // Таймаут голосования (в часах)

// Получаем список согласующих
def customFieldManager = ComponentAccessor.getCustomFieldManager()
def approversField = customFieldManager.getCustomFieldObject(approversCfId)
def approvers = currentIssue.getCustomFieldValue(approversField) as List<ApplicationUser>

if (!approvers || approvers.isEmpty()) {
    log.debug("Нет согласующих — скрипт завершён.")
    return
}

// Получаем дату начала голосования
def votingStartField = customFieldManager.getCustomFieldObject(votingStartCfId)
def votingStartDate = currentIssue.getCustomFieldValue(votingStartField) as Date

if (!votingStartDate) {
    log.debug("Поле 'Дата начала голосования' не заполнено — ожидание старта.")
    return
}

// Проверяем таймаут
def now = new Date()
def hoursPassed = (now.time - votingStartDate.time) / (1000 * 60 * 60)

if (hoursPassed <= votingTimeoutHours) {
    log.debug("Голосование идёт: прошло ${hoursPassed.round(2)} ч. (ждём ${votingTimeoutHours} ч.)")
    return
}

// Сбор голосов из комментариев
def commentManager = ComponentAccessor.getCommentManager()
def comments = commentManager.getComments(currentIssue)

def votes = [:]       // Map<User, "yes"/"no"
def nonVoters = []

approvers.each { user ->
    def userVote = null
    comments.findAll { it.authorApplicationUser == user }.each { c ->
        def body = c.body.toLowerCase()
        if (body.contains("голос: за")) userVote = "yes"
        if (body.contains("голос: против")) userVote = "no"
    }
    if (userVote) {
        votes[user] = userVote
    } else {
        nonVoters << user
    }
}

// Если все проголосовали — не применяем таймаут
if (nonVoters.isEmpty()) {
    log.debug("Все согласующие проголосовали — автопереход не нужен.")
    return
}

// Подсчёт голосов
def yesVotes = votes.values().count { it == "yes" }
def noVotes  = votes.values().count { it == "no" }
log.debug("Результаты голосования: ЗА=${yesVotes}, ПРОТИВ=${noVotes}, не проголосовали=${nonVoters.size()}")

boolean majorityYes = yesVotes > noVotes

// Выполняем переход
def issueService = ComponentAccessor.getIssueService()
def inputParams = issueService.newIssueInputParameters()
def currentUser = ComponentAccessor.getJiraAuthenticationContext().getLoggedInUser()

def transitionId = majorityYes ? actionIdApproved : actionIdRejected
def validation = issueService.validateTransition(currentUser, currentIssue.id, transitionId, inputParams)

if (validation.isValid()) {
    issueService.transition(currentUser, validation)
    log.debug("Переход выполнен автоматически: ${majorityYes ? "Согласовано" : "Отклонено"}")
} else {
    log.error("Ошибка валидации перехода: ${validation.errorCollection}")
}

// Сохраняем изменения
ComponentAccessor.getIssueManager().updateIssue(currentUser, currentIssue, EventDispatchOption.DO_NOT_DISPATCH, false)
