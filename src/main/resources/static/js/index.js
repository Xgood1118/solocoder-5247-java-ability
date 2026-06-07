document.addEventListener('DOMContentLoaded', async () => {
    await loadClasses();
    await loadGradeRules();
    await loadDimensions();
});

async function loadClasses() {
    try {
        const classes = await apiGet('/classes');
        const grid = document.getElementById('classGrid');
        grid.innerHTML = '';

        if (classes.length === 0) {
            grid.innerHTML = '<p class="hint">暂无班级数据</p>';
            return;
        }

        for (const cls of classes) {
            const card = document.createElement('a');
            card.href = `/class/${cls.classId}`;
            card.className = 'class-card';
            card.innerHTML = `
                <h3>${cls.className}</h3>
                <div class="class-info">
                    <p>班主任：${cls.headTeacher}</p>
                    <p>年级：${cls.grade}年级</p>
                </div>
                <span class="student-count">${cls.studentCount} 名学生</span>
            `;
            grid.appendChild(card);
        }
    } catch (e) {
        console.error('加载班级列表失败:', e);
        document.getElementById('classGrid').innerHTML = '<p class="hint">加载失败</p>';
    }
}

async function loadGradeRules() {
    try {
        const rules = await apiGet('/grade-rules');
        const container = document.getElementById('gradeRules');
        container.innerHTML = '';

        for (const rule of rules) {
            const item = document.createElement('div');
            item.className = `grade-item grade-${rule.grade}`;
            item.innerHTML = `
                <div class="grade-letter">${rule.grade}</div>
                <div class="grade-desc">${rule.description}</div>
                <div class="grade-range">${rule.minScore} - ${rule.maxScore} 分</div>
            `;
            container.appendChild(item);
        }
    } catch (e) {
        console.error('加载等级规则失败:', e);
    }
}

async function loadDimensions() {
    try {
        const dims = await apiGet('/dimensions');
        const container = document.getElementById('dimensions');
        container.innerHTML = '';

        for (const dim of dims) {
            const item = document.createElement('div');
            item.className = 'dimension-item';
            item.innerHTML = `
                <div class="dim-name">${dim.name}</div>
                <div class="dim-weight">权重：${(dim.weight * 100).toFixed(0)}%</div>
            `;
            container.appendChild(item);
        }
    } catch (e) {
        console.error('加载维度信息失败:', e);
    }
}
