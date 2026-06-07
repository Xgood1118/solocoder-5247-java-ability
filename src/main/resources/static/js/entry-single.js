let dimensions = [];
let currentDimension = null;
let currentClassId = null;
let students = [];

document.addEventListener('DOMContentLoaded', async () => {
    await loadDimensions();
    await loadClasses();
    await loadSemesters();

    document.getElementById('dimensionSelect').addEventListener('change', onDimensionChange);
    document.getElementById('classSelect').addEventListener('change', onClassChange);
    document.getElementById('singleDimensionForm').addEventListener('submit', onSubmit);
});

async function loadDimensions() {
    dimensions = await apiGet('/dimensions');
    const select = document.getElementById('dimensionSelect');
    dimensions.forEach(dim => {
        const opt = document.createElement('option');
        opt.value = dim.code;
        opt.textContent = dim.name;
        select.appendChild(opt);
    });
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

function onDimensionChange(e) {
    currentDimension = e.target.value;
    updateTable();
}

function onClassChange(e) {
    currentClassId = e.target.value;
    if (currentClassId) {
        loadStudents();
    } else {
        document.getElementById('batchTableContainer').innerHTML = 
            '<p class="hint">请先选择维度和班级</p>';
    }
}

async function loadStudents() {
    try {
        students = await apiGet(`/classes/${currentClassId}/students`);
        updateTable();
    } catch (e) {
        console.error('加载学生列表失败:', e);
    }
}

async function updateTable() {
    const container = document.getElementById('batchTableContainer');

    if (!currentDimension || !currentClassId || students.length === 0) {
        container.innerHTML = '<p class="hint">请先选择维度和班级</p>';
        return;
    }

    try {
        const semester = document.getElementById('semesterSelect').value;
        const results = await apiGet(`/evaluation/class/${currentClassId}?semester=${encodeURIComponent(semester)}`);
        const scoreMap = {};
        results.forEach(r => {
            scoreMap[r.student.studentId] = r.dimensionScores;
        });

        const dim = dimensions.find(d => d.code === currentDimension);

        let tableHtml = `
            <table class="batch-table">
                <thead>
                    <tr>
                        <th>学号</th>
                        <th>姓名</th>
                        <th>${dim ? dim.name : ''}得分</th>
                    </tr>
                </thead>
                <tbody>
        `;

        students.forEach(s => {
            const scores = scoreMap[s.studentId] || {};
            const val = scores[currentDimension];
            tableHtml += `
                <tr>
                    <td>${s.studentId}</td>
                    <td>${s.name}</td>
                    <td>
                        <input type="number" min="0" max="100" step="0.1" 
                               data-student="${s.studentId}"
                               style="width: 100px;"
                               value="${val !== null && val !== undefined ? val : ''}"
                               placeholder="0-100">
                    </td>
                </tr>
            `;
        });

        tableHtml += '</tbody></table>';
        container.innerHTML = tableHtml;
    } catch (e) {
        console.error('加载数据失败:', e);
        container.innerHTML = '<p class="hint">加载失败</p>';
    }
}

async function onSubmit(e) {
    e.preventDefault();

    const semester = document.getElementById('semesterSelect').value;
    const message = document.getElementById('formMessage');

    if (!currentDimension) {
        showMessage(message, '请选择维度', 'error');
        return;
    }
    if (!currentClassId) {
        showMessage(message, '请选择班级', 'error');
        return;
    }

    const inputs = document.querySelectorAll('.batch-table input[type="number"]');
    let savedCount = 0;
    let errorCount = 0;

    for (const input of inputs) {
        const studentId = input.dataset.student;
        if (input.value !== '') {
            const val = parseFloat(input.value);
            if (isNaN(val) || val < 0 || val > 100) {
                errorCount++;
                continue;
            }
            try {
                await apiPost(
                    `/evaluation/${studentId}/dimension/${currentDimension}?semester=${encodeURIComponent(semester)}`,
                    { score: val }
                );
                savedCount++;
            } catch (e) {
                errorCount++;
            }
        }
    }

    if (savedCount > 0) {
        showMessage(message, `成功保存 ${savedCount} 条${errorCount > 0 ? '，失败 ' + errorCount + ' 条' : ''}`, 'success');
    } else {
        showMessage(message, '没有保存任何数据', 'error');
    }
}
