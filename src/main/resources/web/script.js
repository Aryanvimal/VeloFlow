// Scribe Kanban - Core Client Script
const API_URL = '/api/tasks';

let tasks = [];
let draggingCardId = null;

// DOM Elements
const tasksTodo = document.getElementById('tasks-todo');
const tasksInprogress = document.getElementById('tasks-inprogress');
const tasksDone = document.getElementById('tasks-done');

const countTodo = document.getElementById('count-todo');
const countInprogress = document.getElementById('count-inprogress');
const countDone = document.getElementById('count-done');

const totalCount = document.getElementById('total-count');
const progressBar = document.getElementById('progress-bar');
const progressPercent = document.getElementById('progress-percent');

const searchInput = document.getElementById('search-input');
const priorityFilter = document.getElementById('priority-filter');

const taskModal = document.getElementById('task-modal');
const taskForm = document.getElementById('task-form');
const modalTitle = document.getElementById('modal-title');
const taskIdInput = document.getElementById('task-id');
const formTitle = document.getElementById('form-title');
const formDesc = document.getElementById('form-desc');
const formPriority = document.getElementById('form-priority');
const formDuedate = document.getElementById('form-duedate');

// Buttons
const btnOpenAddModal = document.getElementById('btn-open-add-modal');
const btnCloseModal = document.getElementById('btn-close-modal');
const btnCancelModal = document.getElementById('btn-cancel-modal');

// --- Event Listeners ---

window.addEventListener('DOMContentLoaded', () => {
    fetchTasks();
    setupDragAndDrop();
    
    // Modal events
    btnOpenAddModal.addEventListener('click', () => openModal());
    btnCloseModal.addEventListener('click', closeModal);
    btnCancelModal.addEventListener('click', closeModal);
    taskForm.addEventListener('submit', handleFormSubmit);

    // Search and Filter events
    searchInput.addEventListener('input', renderBoard);
    priorityFilter.addEventListener('change', renderBoard);
});

// Close modal if clicking outside the modal box
taskModal.addEventListener('click', (e) => {
    if (e.target === taskModal) {
        closeModal();
    }
});

// --- API Calls ---

async function fetchTasks() {
    try {
        const response = await fetch(API_URL);
        if (!response.ok) throw new Error('Failed to fetch tasks');
        tasks = await response.json();
        renderBoard();
    } catch (error) {
        showToast('Error loading tasks from server', 'error');
        console.error(error);
    }
}

async function handleFormSubmit(e) {
    e.preventDefault();

    const taskId = taskIdInput.value;
    const taskData = {
        title: formTitle.value.trim(),
        description: formDesc.value.trim(),
        priority: formPriority.value,
        dueDate: formDuedate.value,
        status: taskId ? tasks.find(t => t.id === taskId).status : 'TODO'
    };

    if (taskId) {
        taskData.id = taskId;
        try {
            const response = await fetch(API_URL, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(taskData)
            });
            if (!response.ok) throw new Error('Failed to update task');
            showToast('Task updated successfully!', 'success');
        } catch (error) {
            showToast('Error updating task', 'error');
            return;
        }
    } else {
        try {
            const response = await fetch(API_URL, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(taskData)
            });
            if (!response.ok) throw new Error('Failed to create task');
            showToast('Task created successfully!', 'success');
        } catch (error) {
            showToast('Error creating task', 'error');
            return;
        }
    }

    closeModal();
    fetchTasks();
}

async function deleteTask(taskId, cardElement) {
    if (!confirm('Are you sure you want to delete this task?')) return;

    try {
        const response = await fetch(`${API_URL}?id=${taskId}`, {
            method: 'DELETE'
        });
        if (!response.ok) throw new Error('Failed to delete task');
        
        // Visual fade out before re-fetching
        cardElement.classList.add('fade-out');
        cardElement.addEventListener('animationend', () => {
            fetchTasks();
            showToast('Task deleted successfully', 'success');
        });
    } catch (error) {
        showToast('Error deleting task', 'error');
        console.error(error);
    }
}

async function updateTaskStatus(taskId, newStatus) {
    const task = tasks.find(t => t.id === taskId);
    if (!task || task.status === newStatus) return;

    const updatedTask = { ...task, status: newStatus };

    try {
        const response = await fetch(API_URL, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(updatedTask)
        });
        if (!response.ok) throw new Error('Failed to update task status');
        
        // Update local state and re-render
        task.status = newStatus;
        renderBoard();
        showToast(`Moved task to "${formatStatusText(newStatus)}"`, 'success');
    } catch (error) {
        showToast('Error saving status update', 'error');
        console.error(error);
    }
}

// --- Render Logic ---

function renderBoard() {
    // Clear lists
    tasksTodo.innerHTML = '';
    tasksInprogress.innerHTML = '';
    tasksDone.innerHTML = '';

    const searchTerm = searchInput.value.toLowerCase().trim();
    const filterPriority = priorityFilter.value;

    let filteredTasks = tasks.filter(task => {
        const matchesSearch = task.title.toLowerCase().includes(searchTerm) || 
                              (task.description && task.description.toLowerCase().includes(searchTerm));
        const matchesPriority = filterPriority === 'ALL' || task.priority === filterPriority;
        return matchesSearch && matchesPriority;
    });

    // Sort by creation date (newest first)
    filteredTasks.sort((a, b) => b.createdAt - a.createdAt);

    let counts = { TODO: 0, IN_PROGRESS: 0, DONE: 0 };

    filteredTasks.forEach(task => {
        counts[task.status]++;
        const card = createTaskCard(task);
        
        if (task.status === 'TODO') {
            tasksTodo.appendChild(card);
        } else if (task.status === 'IN_PROGRESS') {
            tasksInprogress.appendChild(card);
        } else if (task.status === 'DONE') {
            tasksDone.appendChild(card);
        }
    });

    // Update Counts
    countTodo.textContent = counts.TODO;
    countInprogress.textContent = counts.IN_PROGRESS;
    countDone.textContent = counts.DONE;

    // Update Global Stats
    const total = tasks.length;
    totalCount.textContent = total;
    
    const completed = tasks.filter(t => t.status === 'DONE').length;
    const percentage = total > 0 ? Math.round((completed / total) * 100) : 0;
    
    progressBar.style.width = `${percentage}%`;
    progressPercent.textContent = `${percentage}%`;
}

function createTaskCard(task) {
    const card = document.createElement('div');
    card.className = 'task-card';
    card.setAttribute('draggable', 'true');
    card.setAttribute('data-id', task.id);

    // Title and Actions Row
    const header = document.createElement('div');
    header.className = 'task-card-header';
    
    const title = document.createElement('h4');
    title.textContent = task.title;
    header.appendChild(title);

    const actions = document.createElement('div');
    actions.className = 'task-actions';

    // Edit button
    const editBtn = document.createElement('button');
    editBtn.className = 'btn-icon';
    editBtn.innerHTML = `<svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"></path><path d="M18.5 2.5a2.121 2.121 0 1 1 3 3L12 15l-4 1 1-4z"></path></svg>`;
    editBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        openModal(task);
    });
    actions.appendChild(editBtn);

    // Delete button
    const deleteBtn = document.createElement('button');
    deleteBtn.className = 'btn-icon btn-delete';
    deleteBtn.innerHTML = `<svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"></polyline><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path><line x1="10" y1="11" x2="10" y2="17"></line><line x1="14" y1="11" x2="14" y2="17"></line></svg>`;
    deleteBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        deleteTask(task.id, card);
    });
    actions.appendChild(deleteBtn);

    header.appendChild(actions);
    card.appendChild(header);

    // Description
    if (task.description) {
        const desc = document.createElement('p');
        desc.className = 'task-desc';
        desc.textContent = task.description;
        card.appendChild(desc);
    }

    // Footer
    const footer = document.createElement('div');
    footer.className = 'task-card-footer';

    // Due Date
    const dueDateWrapper = document.createElement('div');
    dueDateWrapper.className = 'task-due-date';
    if (task.dueDate) {
        dueDateWrapper.innerHTML = `
            <svg xmlns="http://www.w3.org/2000/svg" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line></svg>
            <span>${formatDate(task.dueDate)}</span>
        `;
    }
    footer.appendChild(dueDateWrapper);

    // Priority Badge
    const badge = document.createElement('span');
    badge.className = `badge badge-${task.priority.toLowerCase()}`;
    badge.textContent = task.priority;
    footer.appendChild(badge);

    card.appendChild(footer);

    // Drag-start handler
    card.addEventListener('dragstart', (e) => {
        draggingCardId = task.id;
        card.classList.add('dragging');
        e.dataTransfer.effectAllowed = 'move';
        e.dataTransfer.setData('text/plain', task.id);
    });

    card.addEventListener('dragend', () => {
        card.classList.remove('dragging');
        draggingCardId = null;
    });

    return card;
}

// --- Drag & Drop Mechanics ---

function setupDragAndDrop() {
    const columns = document.querySelectorAll('.board-column');

    columns.forEach(col => {
        col.addEventListener('dragover', (e) => {
            e.preventDefault(); // Required to allow dropping
            col.classList.add('drag-over');
        });

        col.addEventListener('dragleave', () => {
            col.classList.remove('drag-over');
        });

        col.addEventListener('drop', (e) => {
            e.preventDefault();
            col.classList.remove('drag-over');
            
            const taskId = e.dataTransfer.getData('text/plain') || draggingCardId;
            const newStatus = col.getAttribute('data-status');
            
            if (taskId) {
                updateTaskStatus(taskId, newStatus);
            }
        });
    });
}

// --- Modal Helper Functions ---

function openModal(task = null) {
    taskModal.classList.add('active');
    if (task) {
        modalTitle.textContent = 'Edit Task';
        taskIdInput.value = task.id;
        formTitle.value = task.title;
        formDesc.value = task.description || '';
        formPriority.value = task.priority;
        formDuedate.value = task.dueDate || '';
    } else {
        modalTitle.textContent = 'Create New Task';
        taskIdInput.value = '';
        taskForm.reset();
        formPriority.value = 'MEDIUM'; // Default
        
        // Default due date to tomorrow
        const tomorrow = new Date();
        tomorrow.setDate(tomorrow.getDate() + 1);
        formDuedate.value = tomorrow.toISOString().split('T')[0];
    }
    formTitle.focus();
}

function closeModal() {
    taskModal.classList.remove('active');
}

// --- Formatting Helpers ---

function formatDate(dateString) {
    if (!dateString) return '';
    const date = new Date(dateString);
    if (isNaN(date.getTime())) return dateString;
    
    // Returns format like "May 28, 2026"
    return date.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}

function formatStatusText(status) {
    switch (status) {
        case 'TODO': return 'To Do';
        case 'IN_PROGRESS': return 'In Progress';
        case 'DONE': return 'Done';
        default: return status;
    }
}

// --- Notification Toast System ---

function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    
    let icon = '';
    if (type === 'success') {
        icon = `<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>`;
    } else if (type === 'error') {
        icon = `<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="8" x2="12" y2="12"></line><line x1="12" y1="16" x2="12.01" y2="16"></line></svg>`;
    }

    toast.innerHTML = `${icon} <span>${message}</span>`;
    container.appendChild(toast);

    // Slide up/out and self-destruct
    setTimeout(() => {
        toast.style.animation = 'fadeOut 0.3s ease forwards';
        toast.addEventListener('animationend', () => {
            toast.remove();
        });
    }, 3000);
}
