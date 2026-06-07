let dimensions = [];
let currentSemester = null;

document.addEventListener('DOMContentLoaded', async () => {
    await loadDimensions();
    await loadClasses();
    await loadSemesters();

    document.getElementById('classSelect').addEventListener('change', onClassChange);
    document.getElementById('studentSelect').addEventListener('change', onStudentChange);
    document.getElementById('entryForm').addEventListener('submit', onSubmit);
});

async function loadDimensions() {
    dimensions = await apiGet('/dimensions');
}

async function loadClasses() {
    const classes = await apiGet('/classes');
    const select = document.getElementById('classSelect');
    classes.forEach(cls => {
        const opt = document.createElement('option');
        opt.value = cls.classId;
        opt.textContent = cls.className;
        select.appendChild(opt);
    });
}

async function loadSemesters() {
    const semesters = await apiGet('/semesters');
    const select = document.getElementById('semesterSelect');
    if (semesters.current) {
        const opt = document.createElement('option');
        opt.value = semesters.current;
        opt.textContent = semesters.current + ' (本学期)';
        select.appendChild(opt);
        currentSemester = semesters.current;
    }
    if (semesters.previous) {
        const opt = document.createElement('option');
        opt.value = semesters.previous;
        opt.textContent = semesters.previous + ' (上学期)';
        select.appendChild(opt);
    }
}

async function onClassChange(e) {
    const classId = e.target.value;
    const studentSelect = document.getElementById('studentSelect');
    studentSelect.innerHTML = '<option value="">请选择学生</option>';
    document.getElementById('scoreInputs').innerHTML = '<p class="hint">请先选择学生</p>';
    document.getElementById('commentInput').value = '';

    if (!classId) return;

    try {
        const students = await apiGet(`/classes/${classId}/students`);
        students.forEach(s => {
            const opt = document.createElement('option');
            opt.value = s.studentId;
            opt.textContent = `${s.name} (${s.studentId})`;
            studentSelect.appendChild(opt);
        });
    } catch (e) {
        console.error('加载学生列表失败:', e);
    }
}

async function onStudentChange(e) {
    const studentId = e.target.value;
    const semester = document.getElementById('semesterSelect').value;
    const container = document.getElementById('scoreInputs');

    if (!studentId) {
        container.innerHTML = '<p class="hint">请先选择学生</p>';
        document.getElementById('commentInput').value = '';
        return;
    }

    try {
        const result = await apiGet(`/evaluation/${studentId}?semester=${encodeURIComponent(semester)}`);
        container.innerHTML = '';

        dimensions.forEach(dim => {
            const score = result?.dimensionScores?.[dim.code];
            const div = document.createElement('div');
            div.className = 'score-input';
            div.innerHTML = `
                <label for="score-${dim.code}">${dim.name}</label>
                <input type="number" id="score-${dim.code}" name="${dim.code}" 
                       min="0" max="100" step="0.1" 
                       placeholder="0-100" 
                       value="${score !== null && score !== undefined ? score : ''}">
                <span class="weight-hint">权重：${(dim.weight * 100).toFixed(0)}%</span>
            `;
            container.appendChild(div);
        });

        document.getElementById('commentInput').value = result?.comment || '';
    } catch (e) {
        console.error('加载学生评价失败:', e);
        container.innerHTML = '<p class="hint">加载失败</p>';
    }
}

async function onSubmit(e) {
    e.preventDefault();

    const studentId = document.getElementById('studentSelect').value;
    const semester = document.getElementById('semesterSelect').value;
    const comment = document.getElementById('commentInput').value;
    const message = document.getElementById('formMessage');

    if (!studentId) {
        showMessage(message, '请选择学生', 'error');
        return;
    }

    const scores = {};
    let hasAnyScore = false;

    dimensions.forEach(dim => {
        const input = document.getElementById(`score-${dim.code}`);
        if (input && input.value !== '') {
            const val = parseFloat(input.value);
            if (isNaN(val) || val < 0 || val > 100) {
                showMessage(message, `${dim.name} 分数必须在 0-100 之间`, 'error');
                return;
            }
            scores[dim.code] = val;
            hasAnyScore = true;
        }
    });

    try {
        const result = await apiPost(`/evaluation/${studentId}?semester=${encodeURIComponent(semester)}`, {
            scores: scores,
            comment: comment
        });

        if (result.success) {
            showMessage(message, result.message, 'success');
        } else {
            showMessage(message, result.message, 'error');
        }
    } catch (e) {
        showMessage(message, '保存失败: ' + e.message, 'error');
    }
}
