import com.atlassian.jira.component.ComponentAccessor

def commentManager = ComponentAccessor.getCommentManager()
def currentUser = ComponentAccessor.getJiraAuthenticationContext().getLoggedInUser()

if (issue.status.name == "В работе") {
    commentManager.create(issue, currentUser, "Работа над задачей началась.", true)
}
