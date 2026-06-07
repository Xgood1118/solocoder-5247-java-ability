let studentId = null;
let currentSemester = null;
let dimensions = [];
let radarChart = null;
let growthChart = null;

document.addEventListener('DOMContentLoaded', async () => {
    studentId = getPathSegment(2);
    if (!studentId) {
        document.body.innerHTML = '<p>无效的学生</p>';
        return;
    }

    await loadDimensions();
    await loadSemesters();
    await loadStudentReport();
});

async function loadDimensions() {
    dimensions = await apiGet('/dimensions');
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
            loadStudentReport();
        });
    } catch (e) {
        console.error('加载学期信息失败:', e);
    }
}

async function loadStudentReport() {
    try {
        const result = await apiGet(`/evaluation/${studentId}?semester=${encodeURIComponent(currentSemester)}`);
        if (!result) {
            document.body.innerHTML = '<p>未找到学生信息</p>';
            return;
        }

        const student = result.student;
        document.getElementById('studentName').textContent = student.name;
        document.getElementById('studentId').textContent = student.studentId;
        document.getElementById('studentClass').textContent = student.className;
        document.getElementById('backLink').href = `/class/${student.classId}`;

        const badge = document.getElementById('gradeBadge');
        badge.className = 'grade-badge ' + (result.grade || '');
        badge.querySelector('.grade-letter').textContent = result.grade || '-';
        badge.querySelector('.grade-desc').textContent = result.gradeDescription || '暂无';

        document.getElementById('weightedScore').textContent = 
            result.weightedScore > 0 ? result.weightedScore.toFixed(2) : '-';

        document.getElementById('commentText').textContent = result.comment || '暂无评语';

        drawRadarChart(result.dimensionScores);
        updateScoreTable(result.dimensionScores);

        document.getElementById('exportPdfBtn').href = 
            `/api/export/student/${studentId}/pdf?semester=${encodeURIComponent(currentSemester)}`;

        await loadGrowthComparison();
    } catch (e) {
        console.error('加载学生报告失败:', e);
    }
}

function drawRadarChart(scores) {
    const ctx = document.getElementById('radarChart');
    if (!ctx) return;

    if (radarChart) {
        radarChart.destroy();
    }

    const labels = dimensions.map(d => d.name);
    const data = dimensions.map(d => scores[d.code] || 0);

    radarChart = new Chart(ctx, {
        type: 'radar',
        data: {
            labels: labels,
            datasets: [{
                label: '得分',
                data: data,
                backgroundColor: 'rgba(102, 126, 234, 0.2)',
                borderColor: 'rgba(102, 126, 234, 1)',
                borderWidth: 2,
                pointBackgroundColor: 'rgba(102, 126, 234, 1)',
                pointRadius: 4
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            scales: {
                r: {
                    beginAtZero: true,
                    max: 100,
                    ticks: { stepSize: 20, font: { size: 11 } },
                    pointLabels: { font: { size: 13 } },
                    grid: { color: '#eee' },
                    angleLines: { color: '#eee' }
                }
            },
            plugins: { legend: { display: false } }
        }
    });
}

async function loadGrowthComparison() {
    try {
        const comparisons = await apiGet(`/growth/${studentId}`);
        drawGrowthChart(comparisons);
        updateScoreTableWithGrowth(comparisons);
    } catch (e) {
        console.error('加载成长对比失败:', e);
    }
}

function drawGrowthChart(comparisons) {
    const ctx = document.getElementById('growthChart');
    if (!ctx) return;

    if (growthChart) {
        growthChart.destroy();
    }

    const labels = comparisons.map(c => c.dimensionName);
    const previousData = comparisons.map(c => c.previousScore || 0);
    const currentData = comparisons.map(c => c.currentScore || 0);

    growthChart = new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [
                {
                    label: '上学期',
                    data: previousData,
                    backgroundColor: 'rgba(150, 150, 150, 0.6)',
                    borderRadius: 4
                },
                {
                    label: '本学期',
                    data: currentData,
                    backgroundColor: 'rgba(102, 126, 234, 0.8)',
                    borderRadius: 4
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            scales: {
                y: {
                    beginAtZero: true,
                    max: 100,
                    title: { display: true, text: '分数' }
                }
            },
            plugins: {
                legend: { position: 'top' }
            }
        }
    });
}

function updateScoreTable(scores) {
    const tbody = document.getElementById('scoreTableBody');
    tbody.innerHTML = '';

    for (const dim of dimensions) {
        const score = scores[dim.code];
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>${dim.name}</td>
            <td>${(dim.weight * 100).toFixed(0)}%</td>
            <td class="no-data">--</td>
            <td>${score !== null && score !== undefined ? score.toFixed(1) : '<span class="no-data">暂无数据</span>'}</td>
            <td class="no-data">--</td>
            <td>${score !== null && score !== undefined ? (score * dim.weight).toFixed(2) : '-'}</td>
        `;
        tbody.appendChild(tr);
    }
}

function updateScoreTableWithGrowth(comparisons) {
    const tbody = document.getElementById('scoreTableBody');
    tbody.innerHTML = '';

    const dimMap = {};
    dimensions.forEach(d => dimMap[d.code] = d);

    for (const cmp of comparisons) {
        const dim = dimMap[cmp.dimensionCode];
        if (!dim) continue;

        let diffHtml = '<span class="no-data">--</span>';
        if (cmp.difference !== null && cmp.difference !== undefined) {
            const sign = cmp.difference > 0 ? '+' : '';
            const className = cmp.improved ? 'improve-up' : 'improve-down';
            const arrow = cmp.significantImprovement ? ' ⬆️' : '';
            diffHtml = `<span class="${className}">${sign}${cmp.difference.toFixed(1)}${arrow}</span>`;
        }

        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>${cmp.dimensionName}</td>
            <td>${(dim.weight * 100).toFixed(0)}%</td>
            <td>${cmp.previousScore !== null && cmp.previousScore !== undefined ? cmp.previousScore.toFixed(1) : '<span class="no-data">暂无</span>'}</td>
            <td>${cmp.currentScore !== null && cmp.currentScore !== undefined ? cmp.currentScore.toFixed(1) : '<span class="no-data">暂无</span>'}</td>
            <td>${diffHtml}</td>
            <td>${cmp.currentScore !== null && cmp.currentScore !== undefined ? (cmp.currentScore * dim.weight).toFixed(2) : '-'}</td>
        `;
        tbody.appendChild(tr);
    }
}
