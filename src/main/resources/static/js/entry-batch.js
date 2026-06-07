let dimensions = [];
let currentClassId = null;
let students = [];

document.addEventListener('DOMContentLoaded', async () => {
    await loadDimensions();
    await loadClasses();
    await loadSemesters();

    document.getElementById('classSelect').addEventListener('change', onClassChange);
    document.getElementById('batchForm').addEventListener('submit', onSubmit);
    document.getElementById('fillExampleBtn').addEventListener('click', fillExample);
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
    }
    if (semesters.previous) {
        const opt = document.createElement('option');
        opt.value = semesters.previous;
        opt.textContent = semesters.previous + ' (上学期)';
        select.appendChild(opt);
    }
}

async function onClassChange(e) {
    currentClassId = e.target.value;
    const container = document.getElementById('batchTableContainer');

    if (!currentClassId) {
        container.innerHTML = '<p class="hint">请先选择班级</p>';
        return;
    }

    try {
        students = await apiGet(`/classes/${currentClassId}/students`);
        const semester = document.getElementById('semesterSelect').value;

        if (students.length === 0) {
            container.innerHTML = '<p class="hint">该班级暂无学生</p>';
            return;
        }

        const results = await apiGet(`/evaluation/class/${currentClassId}?semester=${encodeURIComponent(semester)}`);
        const scoreMap = {};
        results.forEach(r => {
            scoreMap[r.student.studentId] = r.dimensionScores;
        });

        let tableHtml = '<table class="batch-table"><thead><tr><th>学号</th><th>姓名</th>';
        dimensions.forEach(dim => {
            tableHtml += `<th>${dim.name}</th>`;
        });
        tableHtml += '</tr></thead><tbody>';

        students.forEach(s => {
            const scores = scoreMap[s.studentId] || {};
            tableHtml += `<tr>
                <td>${s.studentId}</td>
                <td>${s.name}</td>`;
            dimensions.forEach(dim => {
                const val = scores[dim.code];
                tableHtml += `<td>
                    <input type="number" min="0" max="100" step="0.1" 
                           data-student="${s.studentId}" data-dimension="${dim.code}"
                           value="${val !== null && val !== undefined ? val : ''}">
                </td>`;
            });
            tableHtml += '</tr>';
        });

        tableHtml += '</tbody></table>';
        container.innerHTML = tableHtml;
    } catch (e) {
        console.error('加载数据失败:', e);
        container.innerHTML = '<p class="hint">加载失败</p>';
    }
}

function fillExample() {
    const inputs = document.querySelectorAll('.batch-table input[type="number"]');
    inputs.forEach(input => {
        if (input.value === '') {
            input.value = Math.floor(Math.random() * 30 + 70);
        }
    });
}

async function onSubmit(e) {
    e.preventDefault();

    const semester = document.getElementById('semesterSelect').value;
    const message = document.getElementById('formMessage');

    if (!currentClassId) {
        showMessage(message, '请选择班级', 'error');
        return;
    }

    const studentScores = {};
    const inputs = document.querySelectorAll('.batch-table input[type="number"]');

    inputs.forEach(input => {
        const studentId = input.dataset.student;
        const dim = input.dataset.dimension;
        if (input.value !== '') {
            const val = parseFloat(input.value);
            if (isNaN(val) || val < 0 || val > 100) {
                showMessage(message, `分数必须在 0-100 之间`, 'error');
                return;
            }
            if (!studentScores[studentId]) {
                studentScores[studentId] = {};
            }
            studentScores[studentId][dim] = val;
        }
    });

    if (Object.keys(studentScores).length === 0) {
        showMessage(message, '请至少输入一个分数', 'error');
        return;
    }

    try {
        const result = await apiPost(
            `/evaluation/class/${currentClassId}/batch?semester=${encodeURIComponent(semester)}`,
            { studentScores }
        );

        if (result.success) {
            showMessage(message, result.message, 'success');
        } else {
            showMessage(message, result.message, 'error');
        }
    } catch (e) {
        showMessage(message, '保存失败: ' + e.message, 'error');
    }
}
