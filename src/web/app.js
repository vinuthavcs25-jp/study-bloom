
// STUDYBLOOM - FRONTEND + JAVA BACKEND

const API = "";

// -------------------- PAGE NAVIGATION --------------------

function showPage(page, button) {
    document.querySelectorAll(".page").forEach(section => {
        section.classList.add("hidden");
    });

    const selectedPage = document.getElementById(page);
    if (selectedPage) {
        selectedPage.classList.remove("hidden");
    }

    document.querySelectorAll(".nav-btn").forEach(btn => {
        btn.classList.remove("active");
    });

    if (button) {
        button.classList.add("active");
    }
}

// -------------------- DATE --------------------

const todayDate = document.getElementById("todayDate");

if (todayDate) {
    todayDate.textContent = new Date().toDateString();
}

// -------------------- API HELPER --------------------

async function apiRequest(url, method = "GET", data = null) {
    const options = { method };

    if (data) {
        options.headers = {
            "Content-Type": "application/x-www-form-urlencoded"
        };

        options.body = new URLSearchParams(data);
    }

    const response = await fetch(API + url, options);

    if (!response.ok) {
        throw new Error("Server request failed");
    }

    return response.json();
}

// -------------------- TASKS --------------------

async function loadTasks() {
    try {
        const tasks = await apiRequest("/api/tasks");
        renderTasks(tasks);
    } catch (error) {
        console.error("Could not load tasks:", error);
    }
}

function renderTasks(tasks) {
    const taskList = document.getElementById("taskList");

    if (!taskList) return;

    taskList.innerHTML = "";

    tasks.forEach(task => {
        const li = document.createElement("li");

        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.checked = task.completed;

        const span = document.createElement("span");
        span.textContent = task.text;

        if (task.completed) {
            span.style.textDecoration = "line-through";
        }

        checkbox.addEventListener("change", async () => {
            try {
                const updatedTasks = await apiRequest(
                    "/api/tasks/toggle",
                    "POST",
                    {
                        id: task.id,
                        completed: checkbox.checked
                    }
                );

                renderTasks(updatedTasks);
            } catch (error) {
                alert("Could not update task. Please try again.");
            }
        });

        li.appendChild(checkbox);
        li.appendChild(span);
        taskList.appendChild(li);
    });

    updateDashboard(tasks);
}

async function addTask() {
    const input = document.getElementById("taskInput");
    const text = input.value.trim();

    if (!text) {
        alert("Please enter a task!");
        return;
    }

    try {
        const tasks = await apiRequest(
            "/api/tasks",
            "POST",
            { text: text }
        );

        input.value = "";
        renderTasks(tasks);
    } catch (error) {
        alert("Could not save task. Please try again.");
    }
}

// -------------------- EXAMS --------------------

async function loadExams() {
    try {
        const exams = await apiRequest("/api/exams");
        renderExams(exams);
    } catch (error) {
        console.error("Could not load exams:", error);
    }
}

function renderExams(exams) {
    const examList = document.getElementById("examList");

    if (!examList) return;

    examList.innerHTML = "";

    exams.forEach(exam => {
        const li = document.createElement("li");

        li.textContent = "📅 " + exam.title + " - " + exam.date;

        examList.appendChild(li);
    });

    const examCount = document.getElementById("examCount");

    if (examCount) {
        examCount.textContent = exams.length;
    }
}

async function addExam() {
    const input = document.getElementById("examInput");
    const dateInput = document.getElementById("examDate");

    const title = input.value.trim();
    const date = dateInput.value;

    if (!title || !date) {
        alert("Please enter the exam name and date!");
        return;
    }

    try {
        const exams = await apiRequest(
            "/api/exams",
            "POST",
            {
                title: title,
                date: date
            }
        );

        input.value = "";
        dateInput.value = "";

        renderExams(exams);
    } catch (error) {
        alert("Could not save exam. Please try again.");
    }
}

// -------------------- DASHBOARD --------------------

function updateDashboard(tasks) {
    const total = document.getElementById("taskCount");
    const completed = document.getElementById("completedCount");

    const taskData = tasks || [];

    if (total) {
        total.textContent = taskData.length;
    }

    if (completed) {
        completed.textContent =
            taskData.filter(task => task.completed).length;
    }
}

// -------------------- TIMETABLE --------------------

function generateTimetable() {
    const input = document.getElementById("subjectInput");
    const list = document.getElementById("timetableList");

    const subjects = input.value
        .split(",")
        .map(subject => subject.trim())
        .filter(subject => subject !== "");

    if (subjects.length === 0) {
        alert("Enter your subjects separated by commas!");
        return;
    }

    list.innerHTML = "";

    let hour = 9;

    subjects.forEach(subject => {
        const li = document.createElement("li");

        const time = hour <= 11
            ? hour + ":00 AM"
            : hour === 12
                ? "12:00 PM"
                : (hour - 12) + ":00 PM";

        li.textContent = time + " - " + subject;

        list.appendChild(li);

        hour++;
    });
}

// -------------------- POMODORO TIMER --------------------

let timerSeconds = 25 * 60;
let timerInterval = null;

function updateTimer() {
    const timer = document.getElementById("timer");

    if (!timer) return;

    const minutes = Math.floor(timerSeconds / 60);
    const seconds = timerSeconds % 60;

    timer.textContent =
        String(minutes).padStart(2, "0") + ":" +
        String(seconds).padStart(2, "0");
}

function startTimer() {
    if (timerInterval !== null) return;

    timerInterval = setInterval(() => {
        if (timerSeconds > 0) {
            timerSeconds--;
            updateTimer();
        } else {
            clearInterval(timerInterval);
            timerInterval = null;
            alert("Focus session completed! Take a short break.");
        }
    }, 1000);
}

function resetTimer() {
    clearInterval(timerInterval);
    timerInterval = null;

    timerSeconds = 25 * 60;

    updateTimer();
}

// -------------------- AI STUDY ASSISTANT --------------------

function askAssistant() {
    const input = document.getElementById("question");
    const answer = document.getElementById("answer");

    const question = input.value.trim();

    if (!question) {
        alert("Please enter your study question!");
        return;
    }

    const userMessage = document.createElement("p");
    userMessage.textContent = "You: " + question;

    const botMessage = document.createElement("p");
    botMessage.textContent =
        "StudyBloom: Break this topic into small parts, " +
        "understand the basics and practise with examples!";

    answer.appendChild(userMessage);
    answer.appendChild(botMessage);

    input.value = "";
}

// -------------------- START APPLICATION --------------------

async function initializeStudyBloom() {
    updateTimer();

    await Promise.all([
        loadTasks(),
        loadExams()
    ]);
}

initializeStudyBloom();
