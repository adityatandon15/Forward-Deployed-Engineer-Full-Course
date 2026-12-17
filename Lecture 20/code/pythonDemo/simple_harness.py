"""Dependency-free Python version of the simple Java agent harness."""

from dataclasses import dataclass, field
import sys
import time
import uuid


TICKETS = [
    ("PROJ-101", "Feature", "Discount coupons"),
    ("PROJ-102", "Bug Fix", "Payment timeout fixed"),
    ("PROJ-104", "Improvement", "Faster product search"),
    ("PROJ-105", "Bug Fix", "Cart quantity bug fixed"),
]


@dataclass
class TaskState:
    version: str
    mode: str = "normal"
    id: str = field(default_factory=lambda: str(uuid.uuid4()))
    status: str = "RUNNING"
    tickets: list[tuple[str, str, str]] = field(default_factory=list)
    draft: str = ""
    error: str = ""
    attempt: int = 0
    history: list[str] = field(default_factory=list)
    steps: list[str] = field(default_factory=list)


def get_tickets(task: TaskState) -> bool:
    """Fake Jira tool with two attempts and a short simulated time budget."""
    for attempt in range(1, 3):
        started = time.monotonic()
        time.sleep(0.15 if task.mode == "timeout" else 0.01)

        if time.monotonic() - started > 0.1:
            task.steps.append(f"Jira attempt {attempt} timed out")
            continue

        task.tickets = TICKETS.copy()
        task.steps.append("Jira tool fetched four tickets")
        return True

    task.error = "Jira timed out after two attempts"
    return False


def generate_draft(task: TaskState) -> str:
    """Create release notes locally; no model or external API is used."""
    sections = {"Feature": [], "Improvement": [], "Bug Fix": []}
    for ticket_id, ticket_type, title in task.tickets:
        sections[ticket_type].append(f"- {ticket_id}: {title}")

    draft = "\n\n".join(
        f"## {heading}\n" + "\n".join(sections[ticket_type])
        for heading, ticket_type in [
            ("Features", "Feature"),
            ("Improvements", "Improvement"),
            ("Bug Fixes", "Bug Fix"),
        ]
    )

    if task.mode == "missing" and task.attempt == 1:
        draft = draft.replace("PROJ-105", "")
    return draft


def validate(task: TaskState) -> bool:
    missing = [ticket_id for ticket_id, _, _ in task.tickets if ticket_id not in task.draft]
    task.error = " ".join(f"{ticket_id} is missing." for ticket_id in missing)
    return not missing


def run_harness(version: str, mode: str = "normal") -> TaskState:
    task = TaskState(version=version, mode=mode)
    task.history.append(f"USER: Prepare release notes for version {version}")
    task.steps.append("Fetching Jira tickets")

    if not get_tickets(task):
        task.status = "FAILED"
        return task

    for attempt in range(1, 4):
        task.attempt = attempt
        task.steps.append(f"Generating draft {attempt}")
        task.draft = generate_draft(task)
        task.history.append(f"DRAFT {attempt}:\n{task.draft}")

        if validate(task):
            task.status = "COMPLETED"
            task.steps.append("Validation passed. Task completed.")
            return task

        task.steps.append(f"Validation failed: {task.error}")
        task.history.append(f"VALIDATOR: {task.error}")

    task.status = "FAILED"
    task.error = f"Still invalid after three drafts. {task.error}"
    return task


def main() -> None:
    version = sys.argv[1] if len(sys.argv) > 1 else "1.2"
    mode = sys.argv[2] if len(sys.argv) > 2 else "normal"
    task = run_harness(version, mode)

    print(f"Status: {task.status}")
    print(f"Task ID: {task.id}")
    print(f"Draft attempts: {task.attempt}")
    if task.error:
        print(f"Error: {task.error}")
    print("\nHarness steps:\n" + "\n".join(task.steps))
    print("\nFinal draft:\n" + (task.draft or "(No draft)"))


if __name__ == "__main__":
    main()

