import com.atlassian.jira.component.ComponentAccessor
import com.atlassian.jira.issue.priority.Priority

MutableIssue currentIssue = issue
def priorities = ComponentAccessor.getConstantsManager().getPriorities()

if (currentIssue.summary?.toLowerCase()?.contains("Срочно")) {
    def highPriority = priorities.findByName("Highest")
    if (highPriority) {
        currentIssue.setPriority(highPriority)
    }
}
