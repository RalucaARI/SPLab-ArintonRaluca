const $ = id => document.getElementById(id);

let tree = null;
let selectedId = null;
let editingId = null;
let parentId = null;
let messageTimer = null;
let renderVersion = 0;

const labels = {
    PLANNER: "Planner",
    SEMESTER: "Semester",
    SUBJECT: "Subject",
    ACTIVITIES: "Activities",
    RESOURCES: "Resources",
    ASSIGNMENT: "Assignment",
    EXAM: "Exam",
    NOTE: "Note",
    LINK: "Link"
};

const symbols = {
    PLANNER: "▦",
    SEMESTER: "▤",
    SUBJECT: "▣",
    ACTIVITIES: "▧",
    RESOURCES: "▧",
    ASSIGNMENT: "□",
    EXAM: "◇",
    NOTE: "≡",
    LINK: "↗"
};

const allowedChildren = {
    PLANNER: ["SEMESTER"],
    SEMESTER: ["SUBJECT"],
    ACTIVITIES: ["ASSIGNMENT", "EXAM"],
    RESOURCES: ["NOTE", "LINK"]
};

const protectedTypes = ["PLANNER", "ACTIVITIES", "RESOURCES"];

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    }[character]));
}

function isTask(node) {
    return node.type === "ASSIGNMENT" || node.type === "EXAM";
}

function isResource(node) {
    return node.type === "NOTE" || node.type === "LINK";
}

function safeUrl(value) {
    try {
        const url = new URL(value);
        return ["http:", "https:"].includes(url.protocol)
            ? url.href : "";
    } catch {
        return "";
    }
}

async function api(path, method = "GET", data = null) {
    const options = { method };

    if (data !== null) {
        options.headers = {
            "Content-Type": "application/json"
        };

        options.body = JSON.stringify(data);
    }

    const response = await fetch("/api" + path, options);

    if (!response.ok) {
        const error = await response.json().catch(() => ({}));

        throw new Error(
            error.message || error.detail ||
            "Request failed: " + response.status
        );
    }

    if (response.status === 204) {
        return null;
    }

    return response.json();
}

function showMessage(message, error = false) {
    clearTimeout(messageTimer);

    $("message").textContent = message;
    $("message").className = error ? "message error" : "message";
    $("message").hidden = false;

    messageTimer = setTimeout(() => {
        $("message").hidden = true;
    }, 5000);
}

function findNode(id, node = tree) {
    if (!node) return null;

    if (node.id === id) return node;

    for (const child of node.children || []) {
        const result = findNode(id, child);

        if (result) return result;
    }

    return null;
}

function formatMinutes(minutes) {
    const hours = Math.floor(minutes / 60);
    const rest = minutes % 60;

    return `${hours}h ${rest}m`;
}

function formatDate(value) {
    if (!value) return "No deadline";

    return new Date(value + "T00:00:00").toLocaleDateString(
        "en-GB",
        {
            day: "numeric",
            month: "short",
            year: "numeric"
        }
    );
}

function renderTree(node) {
    const active = selectedId === node.id ? "active" : "";

    const symbol = isTask(node) && node.completed
        ? "✓" : symbols[node.type];

    const children = (node.children || [])
        .map(renderTree)
        .join("");

    return `
        <button class="tree-node ${active}"
                data-select="${node.id}">
            ${symbol} ${escapeHtml(node.name)}
        </button>
        ${children
        ? `<div class="tree-children">${children}</div>`
        : ""}
    `;
}

function getAddTargets(node) {
    if (node.type === "SUBJECT") {
        return (node.children || []).flatMap(child =>
            (allowedChildren[child.type] || []).map(type => ({
                type,
                parentId: child.id
            }))
        );
    }

    return (allowedChildren[node.type] || []).map(type => ({
        type,
        parentId: node.id
    }));
}

function renderHeader(node) {
    const isRoot = node.type === "PLANNER";

    $("pageTitle").textContent =
        isRoot ? "Study overview" : node.name;

    $("pageSubtitle").textContent =
        isRoot ? "Organize your academic life." : labels[node.type];

    $("addButton").hidden = getAddTargets(node).length === 0;
    $("editButton").hidden = protectedTypes.includes(node.type);
    $("deleteButton").hidden = protectedTypes.includes(node.type);
}

function renderSummary(summary) {
    $("subjects").textContent = summary.subjects;
    $("totalTasks").textContent = summary.totalTasks;
    $("completedTasks").textContent = summary.completedTasks;

    $("studyTime").textContent =
        formatMinutes(summary.totalStudyMinutes);

    $("percentage").textContent =
        summary.completionPercentage + "%";

    $("progressBar").style.width =
        summary.completionPercentage + "%";

    $("pendingTasks").textContent = summary.pendingTasks;
    $("upcomingTasks").textContent = summary.upcomingTasks;
    $("overdueTasks").textContent = summary.overdueTasks;

    $("resourceCount").textContent =
        summary.notes + summary.links;
}

function renderDetails(node) {
    const visible = isTask(node) || isResource(node);

    $("detailsPanel").hidden = !visible;

    if (!visible) return;

    const url = safeUrl(node.url);

    $("elementDetails").innerHTML = `
        <p>${escapeHtml(node.description || "No description.")}</p>

        ${isTask(node) ? `
            <p>Deadline: ${escapeHtml(formatDate(node.deadline))}</p>
            <p>Priority: ${escapeHtml(node.priority)}</p>
            <p>Estimated time: ${formatMinutes(node.estimatedMinutes)}</p>
            <p>Status: ${node.completed ? "Completed" : "Pending"}</p>
        ` : ""}

        ${url ? `
            <a href="${escapeHtml(url)}"
               target="_blank" rel="noopener noreferrer">
                Open resource
            </a>
        ` : ""}
    `;
}

function renderTasks(tasks) {
    if (!tasks.length) {
        $("taskList").innerHTML =
            '<div class="empty">No tasks found.</div>';

        return;
    }

    $("taskList").innerHTML = tasks.map(task => `
        <div class="task-row ${task.completed ? "completed" : ""}">

            <input type="checkbox"
                   class="task-check"
                   data-toggle="${task.id}"
                   aria-label="Toggle completion"
                   ${task.completed ? "checked" : ""}>

            <div class="task-info">
                <strong>${escapeHtml(task.name)}</strong>

                <small>
                    ${escapeHtml(task.subjectName)} ·
                    ${labels[task.type]} ·
                    ${escapeHtml(formatDate(task.deadline))} ·
                    ${task.estimatedMinutes} min
                </small>

                ${task.description
        ? `<p>${escapeHtml(task.description)}</p>`
        : ""}
            </div>

            <span class="priority ${escapeHtml(task.priority)}">
                ${escapeHtml(task.priority)}
            </span>

            <div class="task-actions">
                <button class="icon-button"
                        data-edit="${task.id}">Edit</button>

                <button class="icon-button"
                        data-delete="${task.id}">Delete</button>
            </div>

        </div>
    `).join("");
}

function collectResources(node, result = []) {
    if (isResource(node)) result.push(node);

    for (const child of node.children || []) {
        collectResources(child, result);
    }

    return result;
}

function renderResources(node) {
    const resources = collectResources(node);

    if (!resources.length) {
        $("resourceList").innerHTML =
            '<div class="empty">No study resources yet.</div>';

        return;
    }

    $("resourceList").innerHTML = resources.map(resource => {
        const url = safeUrl(resource.url);

        return `
            <article class="resource-card">

                <small>${labels[resource.type]}</small>

                <h3>${escapeHtml(resource.name)}</h3>

                <p>
                    ${escapeHtml(resource.description || "No description.")}
                </p>

                ${url ? `
                    <a href="${escapeHtml(url)}"
                       target="_blank" rel="noopener noreferrer">
                        Open link ↗
                    </a>
                ` : ""}

                <div class="task-actions">
                    <button class="icon-button"
                            data-edit="${resource.id}">Edit</button>

                    <button class="icon-button"
                            data-delete="${resource.id}">Delete</button>
                </div>

            </article>
        `;
    }).join("");
}

async function render() {
    const node = findNode(selectedId) || tree;

    if (!node) return;

    const version = ++renderVersion;

    selectedId = node.id;

    $("tree").innerHTML = renderTree(tree);

    renderHeader(node);
    renderDetails(node);
    renderResources(node);

    const params = new URLSearchParams({
        nodeId: selectedId,
        status: $("statusFilter").value,
        sort: $("sortFilter").value
    });

    try {
        const [summary, tasks] = await Promise.all([
            api("/summary?nodeId=" + selectedId),
            api("/tasks?" + params)
        ]);

        if (version !== renderVersion) return;

        renderSummary(summary);
        renderTasks(tasks);

    } catch (error) {
        if (version === renderVersion) {
            showMessage(error.message, true);
        }
    }
}

async function reload() {
    tree = await api("/tree");

    if (!findNode(selectedId)) {
        selectedId = tree.id;
    }

    await render();
}

function updateFormFields() {
    const type = $("nodeType").value;

    const task = isTask({ type });
    const resource = isResource({ type });

    $("activityFields").hidden = !task;
    $("descriptionFields").hidden = !(task || resource);
    $("linkFields").hidden = type !== "LINK";

    $("nodeUrl").required = type === "LINK";
    $("nodeUrl").disabled = type !== "LINK";

    $("nodeMinutes").disabled = !task;
    $("nodeDeadline").disabled = !task;
}

function openAdd(node) {
    const targets = getAddTargets(node);

    if (!targets.length) return;

    editingId = null;
    parentId = null;

    $("nodeForm").reset();
    $("formError").textContent = "";
    $("formTitle").textContent = "Add element";

    $("nodeType").disabled = false;

    $("nodeType").innerHTML = targets.map(target => `
        <option value="${target.type}"
                data-parent="${target.parentId}">
            ${labels[target.type]}
        </option>
    `).join("");

    $("nodePriority").value = "MEDIUM";
    $("nodeMinutes").value = 0;

    updateFormFields();

    $("nodeDialog").showModal();
}

function openEdit(id) {
    const node = findNode(id);

    if (!node || protectedTypes.includes(node.type)) return;

    editingId = id;
    parentId = null;

    $("nodeForm").reset();
    $("formError").textContent = "";
    $("formTitle").textContent = "Edit element";

    $("nodeType").innerHTML = `
        <option value="${node.type}">
            ${labels[node.type]}
        </option>
    `;

    $("nodeType").disabled = true;

    $("nodeName").value = node.name;
    $("nodeDescription").value = node.description || "";
    $("nodeDeadline").value = node.deadline || "";
    $("nodePriority").value = node.priority || "MEDIUM";
    $("nodeMinutes").value = node.estimatedMinutes || 0;
    $("nodeCompleted").checked = Boolean(node.completed);
    $("nodeUrl").value = node.url || "";

    updateFormFields();

    $("nodeDialog").showModal();
}

function nodeData(node) {
    return {
        name: node.name,
        type: node.type,
        description: node.description,
        deadline: node.deadline,
        priority: node.priority,
        estimatedMinutes: node.estimatedMinutes,
        completed: node.completed,
        url: node.url
    };
}

async function deleteNode(id) {
    const node = findNode(id);

    if (!node) return;

    if (!confirm(
        `Delete "${node.name}" and all elements inside it?`
    )) return;

    try {
        await api("/nodes/" + id, "DELETE");
        await reload();
        showMessage("Element deleted successfully.");

    } catch (error) {
        showMessage(error.message, true);
    }
}

async function toggleTask(id, completed) {
    const node = findNode(id);

    if (!node) return;

    try {
        await api("/nodes/" + id, "PUT", {
            ...nodeData(node),
            completed
        });

        await reload();

        showMessage(
            completed ? "Task completed!" : "Task reopened."
        );

    } catch (error) {
        showMessage(error.message, true);
        await render();
    }
}

$("nodeForm").addEventListener("submit", async event => {
    event.preventDefault();

    const saveButton = event.submitter;

    if (saveButton) saveButton.disabled = true;

    const option = $("nodeType").selectedOptions[0];

    parentId = editingId === null
        ? Number(option.dataset.parent) : null;

    const type = $("nodeType").value;
    const task = isTask({ type });

    const data = {
        parentId,
        name: $("nodeName").value.trim(),
        type,
        description: $("nodeDescription").value.trim() || null,
        deadline: task ? $("nodeDeadline").value || null : null,
        priority: task ? $("nodePriority").value : null,
        estimatedMinutes: task
            ? Number($("nodeMinutes").value || 0) : 0,
        completed: task && $("nodeCompleted").checked,
        url: type === "LINK" ? $("nodeUrl").value.trim() : null
    };

    try {
        const editing = editingId !== null;

        if (editing) {
            await api("/nodes/" + editingId, "PUT", data);
        } else {
            const result = await api("/nodes", "POST", data);

            if (type === "SEMESTER" || type === "SUBJECT") {
                selectedId = result.id;
            }
        }

        $("nodeDialog").close();

        await reload();

        showMessage(
            editing ? "Element updated." : "Element added."
        );

    } catch (error) {
        if ($("nodeDialog").open) {
            $("formError").textContent = error.message;
        } else {
            showMessage(error.message, true);
        }
    } finally {
        if (saveButton) saveButton.disabled = false;
    }
});

document.addEventListener("click", event => {
    const button = event.target.closest("button");

    if (!button) return;

    if (button.dataset.select) {
        selectedId = Number(button.dataset.select);
        render();
    }

    if (button.dataset.edit) {
        openEdit(Number(button.dataset.edit));
    }

    if (button.dataset.delete) {
        deleteNode(Number(button.dataset.delete));
    }
});

document.addEventListener("change", event => {
    if (event.target.dataset.toggle) {
        event.target.disabled = true;

        toggleTask(
            Number(event.target.dataset.toggle),
            event.target.checked
        );
    }
});

$("dashboardButton").onclick = () => {
    if (!tree) return;

    selectedId = tree.id;
    render();
};

$("addSemester").onclick = () => {
    if (tree) openAdd(tree);
};

$("addButton").onclick = () => {
    const node = findNode(selectedId);

    if (node) openAdd(node);
};

$("editButton").onclick = () => openEdit(selectedId);
$("deleteButton").onclick = () => deleteNode(selectedId);

$("nodeType").onchange = updateFormFields;

$("statusFilter").onchange = render;
$("sortFilter").onchange = render;

$("closeDialog").onclick = () => $("nodeDialog").close();
$("cancelButton").onclick = () => $("nodeDialog").close();

reload().catch(error => showMessage(error.message, true));