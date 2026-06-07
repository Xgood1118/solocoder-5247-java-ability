let currentClassId = null;
let currentSemester = null;
let dimensions = [];

document.addEventListener('DOMContentLoaded', async () => {
    currentClassId = getPathSegment(2);
    if (!currentClassId) {
        document.body.innerHTML = '<p>无效的班级</p>';
        return;
    }

    await loadDimensions();
    await loadClassInfo();
    await loadSemesters();
    await loadStudents();
});

async function loadDimensions() {
    dimensions = await apiGet('/dimensions');
}

async function loadClassInfo() {
    try {
        const cls = await apiGet(`/classes/${currentClassId}`);
        if (cls) {
            document.getElementById('classTitle').textContent = cls.className;
            document.getElementById('classSubtitle').textContent = 
                `班主任：${cls.headTeacher} | ${cls.studentCount} 名学生`;
        }
    } catch (e) {
        console.error('加载班级信息失败:', e);
    }
}

async function loadSemesters() {
    try {
        const semesters = await apiGet('/semesters');
        const select = document.getElementById('semesterSelect');
        select.innerHTML = '';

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

        select.addEventListener('change', (e) => {
            currentSemester = e.target.value;
            loadStudents();
        });
    } catch (e) {
        console.error('加载学期信息失败:', e);
    }
}

async function loadStudents() {
    try {
        const results = await apiGet(`/evaluation/class/${currentClassId}?semester=${encodeURIComponent(currentSemester)}`);
        const grid = document.getElementById('studentGrid');
        grid.innerHTML = '';

        if (results.length === 0) {
            grid.innerHTML = '<p class="hint">暂无学生数据</p>';
            return;
        }

        for (const result of results) {
            const card = document.createElement('a');
            card.href = `/student/${result.student.studentId}`;
            card.className = 'student-card';

            const hasScore = result.dimensionScores && Object.values(result.dimensionScores).some(v => v !== null && v !== undefined);

            card.innerHTML = `
                <div class="radar-thumb">
                    <canvas id="radar-${result.student.studentId}"></canvas>
                </div>
                <div class="student-name">${result.student.name}</div>
                <div class="student-score">${hasScore ? result.weightedScore.toFixed(1) + ' 分' : '暂无数据'}</div>
                <span class="student-grade" style="background: ${GRADE_COLORS[result.grade] || '#ccc'}; color: white;">
                    ${result.grade || '-'}
                </span>
            `;
            grid.appendChild(card);

            if (hasScore) {
                drawMiniRadar(result.student.studentId, result.dimensionScores);
            }
        }

        updateClassSummary(results);
        document.getElementById('exportExcelBtn').href = 
            `/api/export/class/${currentClassId}/excel?semester=${encodeURIComponent(currentSemester)}`;
    } catch (e) {
        console.error('加载学生数据失败:', e);
        document.getElementById('studentGrid').innerHTML = '<p class="hint">加载失败</p>';
    }
}

function drawMiniRadar(studentId, scores) {
    const ctx = document.getElementById(`radar-${studentId}`);
    if (!ctx) return;

    const labels = dimensions.map(d => d.name);
    const data = dimensions.map(d => scores[d.code] || 0);

    new Chart(ctx, {
        type: 'radar',
        data: {
            labels: labels,
            datasets: [{
                data: data,
                backgroundColor: 'rgba(102, 126, 234, 0.2)',
                borderColor: 'rgba(102, 126, 234, 1)',
                borderWidth: 2,
                pointRadius: 0
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            scales: {
                r: {
                    beginAtZero: true,
                    max: 100,
                    ticks: { display: false, stepSize: 20 },
                    pointLabels: { display: false },
                    grid: { color: '#eee' },
                    angleLines: { color: '#eee' }
                }
            },
            plugins: { legend: { display: false } }
        }
    });
}

function updateClassSummary(results) {
    const scores = results
        .filter(r => r.weightedScore > 0)
        .map(r => r.weightedScore);

    const summary = document.getElementById('classSummary');
    if (scores.length === 0) {
        summary.innerHTML = '<p class="hint">暂无有效数据</p>';
        return;
    }

    const avg = scores.reduce((a, b) => a + b, 0) / scores.length;
    const max = Math.max(...scores);
    const min = Math.min(...scores);

    const gradeCounts = { A: 0, B: 0, C: 0, D: 0 };
    results.forEach(r => {
        if (gradeCounts[r.grade] !== undefined) {
            gradeCounts[r.grade]++;
        }
    });

    summary.innerHTML = `
        <div class="summary-item">
            <div class="summary-label">平均分</div>
            <div class="summary-value">${avg.toFixed(1)}</div>
        </div>
        <div class="summary-item">
            <div class="summary-label">最高分</div>
            <div class="summary-value">${max.toFixed(1)}</div>
        </div>
        <div class="summary-item">
            <div class="summary-label">最低分</div>
            <div class="summary-value">${min.toFixed(1)}</div>
        </div>
        <div class="summary-item">
            <div class="summary-label">A等</div>
            <div class="summary-value">${gradeCounts.A}</div>
        </div>
        <div class="summary-item">
            <div class="summary-label">B等</div>
            <div class="summary-value">${gradeCounts.B}</div>
        </div>
        <div class="summary-item">
            <div class="summary-label">C等</div>
            <div class="summary-value">${gradeCounts.C}</div>
        </div>
    `;
}
