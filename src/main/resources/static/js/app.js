let currentPage = 0;
let sortBy = 'name';
let sortDirection = 'asc';
let searchTimer;
let pendingDeleteId = null;
let employeeModal, detailsModal, deleteModal;

const EMAIL_PATTERN = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

document.addEventListener('DOMContentLoaded', async () => {
  employeeModal = new bootstrap.Modal(document.getElementById('employeeModal'));
  detailsModal = new bootstrap.Modal(document.getElementById('detailsModal'));
  deleteModal = new bootstrap.Modal(document.getElementById('deleteModal'));

  document.getElementById('employeeForm').addEventListener('submit', saveEmployee);
  document.getElementById('joiningDate').max = todayIsoDate();

  await loadDepartments();
  await loadDashboard();
  await loadEmployees();
});

function todayIsoDate() {
  const now = new Date();
  const offsetMs = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offsetMs).toISOString().slice(0, 10);
}

function showMessage(text, type = 'success') {
  const el = document.getElementById('message');
  el.textContent = text;
  el.className = `alert alert-${type}`;
  window.scrollTo({ top: 0, behavior: 'smooth' });
  setTimeout(() => el.classList.add('d-none'), 4500);
}

async function api(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) }
  });
  if (!response.ok) {
    let payload = null;
    try {
      payload = await response.json();
    } catch {
      payload = null;
    }
    const message = payload?.message || payload?.detail || payload?.error || `Request failed (${response.status})`;
    const err = new Error(message);
    err.fieldErrors = payload?.fieldErrors || null;
    throw err;
  }
  if (response.status === 204) return null;
  return response.json();
}

async function loadDepartments() {
  try {
    const departments = await api('/api/departments');
    const filter = document.getElementById('departmentFilter');
    const form = document.getElementById('departmentId');
    departments.forEach(d => {
      filter.add(new Option(d.departmentName, d.id));
      form.add(new Option(d.departmentName, d.id));
    });
  } catch (e) {
    showMessage('Could not load departments: ' + e.message, 'danger');
  }
}

async function loadDashboard() {
  try {
    const d = await api('/api/dashboard');
    document.getElementById('totalEmployees').textContent = d.totalEmployees;
    document.getElementById('activeEmployees').textContent = d.activeEmployees;
    document.getElementById('inactiveEmployees').textContent = d.inactiveEmployees;
    document.getElementById('totalDepartments').textContent = d.totalDepartments;
  } catch (e) {
    showMessage('Could not load dashboard counts: ' + e.message, 'danger');
  }
}

function buildFilterParams(includePagination = true) {
  const params = new URLSearchParams({ sortBy, direction: sortDirection });
  if (includePagination) {
    params.set('page', currentPage);
    params.set('size', document.getElementById('pageSize').value);
  }
  const q = document.getElementById('search').value.trim();
  const departmentId = document.getElementById('departmentFilter').value;
  const active = document.getElementById('statusFilter').value;
  if (q) params.set('q', q);
  if (departmentId) params.set('departmentId', departmentId);
  if (active !== '') params.set('active', active);
  return params;
}

function updateResetButtonVisibility() {
  const hasFilter = Boolean(
    document.getElementById('search').value.trim() ||
    document.getElementById('departmentFilter').value ||
    document.getElementById('statusFilter').value !== ''
  );
  document.getElementById('resetFiltersBtn').classList.toggle('d-none', !hasFilter);
}

function updateSortIndicators() {
  ['name', 'jobTitle', 'joiningDate'].forEach(col => {
    const icon = document.getElementById(`sort-icon-${col}`);
    if (icon) {
      icon.textContent = col === sortBy ? (sortDirection === 'asc' ? '↑' : '↓') : '';
    }
  });
  const sortSelect = document.getElementById('sortSelect');
  const combined = `${sortBy}:${sortDirection}`;
  if ([...sortSelect.options].some(o => o.value === combined)) {
    sortSelect.value = combined;
  }
}

async function loadEmployees() {
  updateResetButtonVisibility();
  updateSortIndicators();

  const tbody = document.getElementById('employeeRows');
  tbody.innerHTML = '<tr><td colspan="6" class="text-center py-5 text-secondary">Loading employees...</td></tr>';

  try {
    const data = await api('/api/employees?' + buildFilterParams(true).toString());
    if (!data.content.length) {
      tbody.innerHTML = `
        <tr>
          <td colspan="6">
            <div class="empty-state">
              <strong>No employees found</strong>
              <div class="small mb-2">Try changing your search query or filters.</div>
              <button type="button" class="btn btn-sm btn-outline-primary" onclick="resetFilters()">Reset filters</button>
            </div>
          </td>
        </tr>`;
    } else {
      tbody.innerHTML = data.content.map(e => `
        <tr>
          <td>
            <div class="person-name">${escapeHtml(e.name)}</div>
            <div class="person-email">${escapeHtml(e.email)}</div>
          </td>
          <td>${escapeHtml(e.jobTitle)}</td>
          <td>${escapeHtml(e.departmentName)}</td>
          <td>${escapeHtml(e.joiningDate)}</td>
          <td>
            <span class="status-pill ${e.activeStatus ? 'status-active' : 'status-inactive'}">
              ${e.activeStatus ? 'Active' : 'Inactive'}
            </span>
          </td>
          <td class="text-end text-nowrap">
            <button type="button" class="action-btn" onclick="viewEmployee(${e.id})">View</button>
            <button type="button" class="action-btn" onclick="editEmployee(${e.id})">Edit</button>
            <button type="button" class="action-btn muted" onclick="toggleStatus(${e.id}, ${!e.activeStatus})">
              ${e.activeStatus ? 'Deactivate' : 'Activate'}
            </button>
            <button type="button" class="action-btn delete" onclick="promptDelete(${e.id}, '${escapeJs(e.name)}')">Delete</button>
          </td>
        </tr>`).join('');
    }

    const total = data.totalElements;
    document.getElementById('pageInfo').textContent = total
      ? `Showing ${data.number * data.size + 1}-${Math.min((data.number + 1) * data.size, total)} of ${total} employees`
      : '0 employees';
    document.getElementById('prevBtn').disabled = data.first;
    document.getElementById('nextBtn').disabled = data.last || data.totalPages === 0;
  } catch (e) {
    tbody.innerHTML = `<tr><td colspan="6" class="text-center text-danger py-5">Unable to load employees: ${escapeHtml(e.message)}</td></tr>`;
  }
}

function debouncedLoad() {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(() => {
    currentPage = 0;
    loadEmployees();
  }, 300);
}

function applyFilters() {
  currentPage = 0;
  loadEmployees();
}

function resetFilters() {
  document.getElementById('search').value = '';
  document.getElementById('departmentFilter').value = '';
  document.getElementById('statusFilter').value = '';
  currentPage = 0;
  loadEmployees();
}

function toggleSort(column) {
  if (sortBy === column) {
    sortDirection = sortDirection === 'asc' ? 'desc' : 'asc';
  } else {
    sortBy = column;
    sortDirection = column === 'joiningDate' ? 'desc' : 'asc';
  }
  currentPage = 0;
  loadEmployees();
}

function onSortSelectChange() {
  const [col, dir] = document.getElementById('sortSelect').value.split(':');
  sortBy = col;
  sortDirection = dir;
  currentPage = 0;
  loadEmployees();
}

function changePage(delta) {
  currentPage = Math.max(0, currentPage + delta);
  loadEmployees();
}

function exportCsv() {
  const url = '/api/employees/export?' + buildFilterParams(false).toString();
  window.location.href = url;
}

function clearFormErrors() {
  const banner = document.getElementById('formError');
  banner.textContent = '';
  banner.classList.add('d-none');

  ['name', 'email', 'jobTitle', 'departmentId', 'joiningDate'].forEach(field => {
    const input = document.getElementById(field);
    const errEl = document.getElementById(`error-${field}`);
    if (input) input.classList.remove('is-invalid');
    if (errEl) errEl.textContent = '';
  });
}

function setFieldError(field, message) {
  const input = document.getElementById(field);
  const errEl = document.getElementById(`error-${field}`);
  if (input) input.classList.add('is-invalid');
  if (errEl) errEl.textContent = message;
}

function validateClientForm() {
  let valid = true;
  const name = document.getElementById('name').value.trim();
  const email = document.getElementById('email').value.trim();
  const jobTitle = document.getElementById('jobTitle').value.trim();
  const departmentId = document.getElementById('departmentId').value;
  const joiningDate = document.getElementById('joiningDate').value;

  if (name.length < 2) {
    setFieldError('name', 'Employee name must be at least 2 characters.');
    valid = false;
  }
  if (!EMAIL_PATTERN.test(email)) {
    setFieldError('email', 'Enter a valid email address (e.g. name@company.com).');
    valid = false;
  }
  if (jobTitle.length < 2) {
    setFieldError('jobTitle', 'Job title must be at least 2 characters.');
    valid = false;
  }
  if (!departmentId) {
    setFieldError('departmentId', 'Please select a department.');
    valid = false;
  }
  if (!joiningDate) {
    setFieldError('joiningDate', 'Joining date is required.');
    valid = false;
  } else if (joiningDate > todayIsoDate()) {
    setFieldError('joiningDate', 'Joining date cannot be in the future.');
    valid = false;
  }
  return valid;
}

function openCreate() {
  document.getElementById('employeeForm').reset();
  document.getElementById('employeeId').value = '';
  document.getElementById('formTitle').textContent = 'Add employee';
  document.getElementById('activeStatus').value = 'true';
  clearFormErrors();
  employeeModal.show();
}

async function editEmployee(id) {
  try {
    const e = await api('/api/employees/' + id);
    clearFormErrors();
    document.getElementById('employeeId').value = e.id;
    document.getElementById('name').value = e.name;
    document.getElementById('email').value = e.email;
    document.getElementById('jobTitle').value = e.jobTitle;
    document.getElementById('departmentId').value = e.departmentId;
    document.getElementById('joiningDate').value = e.joiningDate;
    document.getElementById('activeStatus').value = String(e.activeStatus);
    document.getElementById('formTitle').textContent = 'Edit employee';
    employeeModal.show();
  } catch (err) {
    showMessage(err.message, 'danger');
  }
}

async function saveEmployee(event) {
  event.preventDefault();
  clearFormErrors();

  if (!validateClientForm()) {
    return;
  }

  const id = document.getElementById('employeeId').value;
  const payload = {
    name: document.getElementById('name').value.trim(),
    email: document.getElementById('email').value.trim(),
    jobTitle: document.getElementById('jobTitle').value.trim(),
    departmentId: Number(document.getElementById('departmentId').value),
    joiningDate: document.getElementById('joiningDate').value,
    activeStatus: document.getElementById('activeStatus').value === 'true'
  };

  const btn = document.getElementById('saveBtn');
  btn.disabled = true;
  btn.textContent = 'Saving...';

  try {
    await api(id ? '/api/employees/' + id : '/api/employees', {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify(payload)
    });
    employeeModal.hide();
    showMessage(id ? 'Employee updated successfully.' : 'Employee added successfully.');
    await loadEmployees();
    await loadDashboard();
  } catch (e) {
    if (e.fieldErrors) {
      Object.entries(e.fieldErrors).forEach(([field, msg]) => setFieldError(field, msg));
    }
    const banner = document.getElementById('formError');
    banner.textContent = e.message;
    banner.classList.remove('d-none');
  } finally {
    btn.disabled = false;
    btn.textContent = 'Save employee';
  }
}

async function viewEmployee(id) {
  try {
    const e = await api('/api/employees/' + id);
    const createdText = e.createdAt ? formatTimestamp(e.createdAt) : '—';
    const updatedText = e.updatedAt ? formatTimestamp(e.updatedAt) : '—';
    document.getElementById('detailsBody').innerHTML = `
      <div class="mb-3 d-flex justify-content-between align-items-start gap-2">
        <div>
          <div class="h5 fw-bold mb-1">${escapeHtml(e.name)}</div>
          <div class="text-secondary">${escapeHtml(e.jobTitle)}</div>
        </div>
        <span class="status-pill ${e.activeStatus ? 'status-active' : 'status-inactive'}">
          ${e.activeStatus ? 'Active' : 'Inactive'}
        </span>
      </div>
      <dl class="row mb-0">
        <dt class="col-5 text-secondary">Email</dt><dd class="col-7">${escapeHtml(e.email)}</dd>
        <dt class="col-5 text-secondary">Department</dt><dd class="col-7">${escapeHtml(e.departmentName)}</dd>
        <dt class="col-5 text-secondary">Joining date</dt><dd class="col-7">${escapeHtml(e.joiningDate)}</dd>
        <dt class="col-5 text-secondary">Created</dt><dd class="col-7">${escapeHtml(createdText)}</dd>
        <dt class="col-5 text-secondary">Last updated</dt><dd class="col-7">${escapeHtml(updatedText)}</dd>
      </dl>
      <div class="d-flex flex-wrap gap-2 mt-4">
        <button type="button" class="btn btn-primary btn-sm" onclick="detailsModal.hide(); editEmployee(${e.id})">Edit details</button>
        <button type="button" class="btn btn-outline-secondary btn-sm" onclick="toggleStatus(${e.id}, ${!e.activeStatus}, true)">
          ${e.activeStatus ? 'Deactivate' : 'Activate'}
        </button>
      </div>`;
    detailsModal.show();
  } catch (err) {
    showMessage(err.message, 'danger');
  }
}

async function toggleStatus(id, activeStatus, closeDetails = false) {
  try {
    await api(`/api/employees/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ activeStatus })
    });
    if (closeDetails) detailsModal.hide();
    showMessage(activeStatus ? 'Employee activated successfully.' : 'Employee deactivated successfully.');
    await loadEmployees();
    await loadDashboard();
  } catch (e) {
    showMessage(e.message, 'danger');
  }
}

function promptDelete(id, name) {
  pendingDeleteId = id;
  document.getElementById('deleteTargetName').textContent = name;
  deleteModal.show();
}

async function confirmDelete() {
  if (!pendingDeleteId) return;
  const btn = document.getElementById('confirmDeleteBtn');
  btn.disabled = true;
  btn.textContent = 'Deleting...';
  try {
    await api('/api/employees/' + pendingDeleteId, { method: 'DELETE' });
    deleteModal.hide();
    pendingDeleteId = null;
    showMessage('Employee deleted successfully.');
    await loadEmployees();
    await loadDashboard();
  } catch (e) {
    showMessage(e.message, 'danger');
  } finally {
    btn.disabled = false;
    btn.textContent = 'Delete';
  }
}

function formatTimestamp(isoString) {
  const date = new Date(isoString);
  return Number.isNaN(date.getTime()) ? isoString : date.toLocaleString();
}

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, c => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[c]));
}

function escapeJs(value) {
  return String(value ?? '').replace(/\\/g, '\\\\').replace(/'/g, "\\'");
}
