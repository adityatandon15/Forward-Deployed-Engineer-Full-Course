// Dependency-free JavaScript version of the simple Java agent harness.

const TICKETS = [
  ["PROJ-101", "Feature", "Discount coupons"],
  ["PROJ-102", "Bug Fix", "Payment timeout fixed"],
  ["PROJ-104", "Improvement", "Faster product search"],
  ["PROJ-105", "Bug Fix", "Cart quantity bug fixed"],
];

const wait = (milliseconds) =>
  new Promise((resolve) => setTimeout(resolve, milliseconds));

function createTask(version, mode = "normal") {
  return {
    id: crypto.randomUUID(),
    version,
    mode,
    status: "RUNNING",
    tickets: [],
    draft: "",
    error: "",
    attempt: 0,
    history: [],
    steps: [],
  };
}

async function getTickets(task) {
  for (let attempt = 1; attempt <= 2; attempt += 1) {
    const started = Date.now();
    await wait(task.mode === "timeout" ? 150 : 10);

    if (Date.now() - started > 100) {
      task.steps.push(`Jira attempt ${attempt} timed out`);
      continue;
    }

    task.tickets = [...TICKETS];
    task.steps.push("Jira tool fetched four tickets");
    return true;
  }

  task.error = "Jira timed out after two attempts";
  return false;
}

function generateDraft(task) {
  const sections = { Feature: [], Improvement: [], "Bug Fix": [] };

  for (const [ticketId, ticketType, title] of task.tickets) {
    sections[ticketType].push(`- ${ticketId}: ${title}`);
  }

  let draft = [
    `## Features\n${sections.Feature.join("\n")}`,
    `## Improvements\n${sections.Improvement.join("\n")}`,
    `## Bug Fixes\n${sections["Bug Fix"].join("\n")}`,
  ].join("\n\n");

  if (task.mode === "missing" && task.attempt === 1) {
    draft = draft.replace("PROJ-105", "");
  }
  return draft;
}

function validate(task) {
  const missing = task.tickets
    .map(([ticketId]) => ticketId)
    .filter((ticketId) => !task.draft.includes(ticketId));

  task.error = missing.map((ticketId) => `${ticketId} is missing.`).join(" ");
  return missing.length === 0;
}

async function runHarness(version, mode = "normal") {
  const task = createTask(version, mode);
  task.history.push(`USER: Prepare release notes for version ${version}`);
  task.steps.push("Fetching Jira tickets");

  if (!(await getTickets(task))) {
    task.status = "FAILED";
    return task;
  }

  for (let attempt = 1; attempt <= 3; attempt += 1) {
    task.attempt = attempt;
    task.steps.push(`Generating draft ${attempt}`);
    task.draft = generateDraft(task);
    task.history.push(`DRAFT ${attempt}:\n${task.draft}`);

    if (validate(task)) {
      task.status = "COMPLETED";
      task.steps.push("Validation passed. Task completed.");
      return task;
    }

    task.steps.push(`Validation failed: ${task.error}`);
    task.history.push(`VALIDATOR: ${task.error}`);
  }

  task.status = "FAILED";
  task.error = `Still invalid after three drafts. ${task.error}`;
  return task;
}

async function main() {
  const version = process.argv[2] || "1.2";
  const mode = process.argv[3] || "normal";
  const task = await runHarness(version, mode);

  console.log(`Status: ${task.status}`);
  console.log(`Task ID: ${task.id}`);
  console.log(`Draft attempts: ${task.attempt}`);
  if (task.error) console.log(`Error: ${task.error}`);
  console.log(`\nHarness steps:\n${task.steps.join("\n")}`);
  console.log(`\nFinal draft:\n${task.draft || "(No draft)"}`);
}

main();

