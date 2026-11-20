const { createApp, ref, computed, nextTick, watch } = Vue;
createApp({
  setup() {
    const tab = ref('schedule');
    const schemes = ref([]);
    const selectedScheme = ref('');
    const confirmedScheme = ref('');
    const currentItems = ref([]);
    const currentScore = ref('');
    const evaluation = ref('');
    const evaluating = ref(false);
    const messages = ref([]);
    const loadingHistory = ref(false);
    const input = ref('');
    const running = ref(false);
    const aiThinking = ref(false);
    const dropTarget = ref('');
    const draggingItem = ref(null);
    const periods = [1, 3, 5, 7, 9];
    const scheduleView = ref('class');   // class/teachingClass/teacher/room
    const scheduleFilter = ref('');
    const quickMsgs = ['把张建国老师周三的课调到周四', '把数据结构调到周五下午', '帮我重新一键排课'];
    const overview = ref({});
    const students = ref([]);
    const teachers = ref([]);
    const classes = ref([]);
    const coursesList = ref([]);
    const tempActs = ref([]);
    const practices = ref([]);
    const tempActForm = ref({ show: false, id: null, title: '', type: '停课', dayOfWeek: 1, startPeriod: 1, endPeriod: 2, room: '', description: '' });
    const practiceForm = ref({ show: false, id: null, type: '课程设计', name: '', className: '', startWeek: 1, endWeek: 8, description: '' });
    const holidayForm = ref({ show: false, id: null, name: '', startDate: '', endDate: '' });
    const termForm = ref({ show: false, id: null, xn: '2026', xq: '1', termStartDate: '', weeksPerTerm: 18 });
    const groups = ref([]);
    const rules = ref([]);
    const rooms = ref([]);
    const holidays = ref([]);
    const studentModal = ref({ show: false, title: '', list: [] });
    const arrConfig = ref([]);
    const groupForm = ref({ show: false, id: null, name: '', description: '', version: 'v1.0' });
    const selectedGroupId = ref(null);
    const ruleForm = ref({ show: false, id: null, name: '', code: '', type: '软约束', description: '', weight: 1 });
    const groupRuleForm = ref({ show: false, groupId: null, groupName: '', checkedRuleIds: [] });
    const arrConfigForm = ref({ show: false, id: null, xn: '2026', xq: '1', termStartDate: '', weeksPerTerm: 18, daysPerWeek: 5, morningPeriods: 4, afternoonPeriods: 4, eveningPeriods: 0, arrangeSaturday: false, arrangeSunday: false });
    const teacherForm = ref({ show: false, id: null, name: '', maxHoursPerWeek: 20, preferredTimes: '', avoidTimes: '' });
    const dcFields = ref({});
    const dcMapping = ref({});
    const dcTable = ref('schedule_result');
    const dcFormat = ref('excel');
    const dcResult = ref(null);
    const pullResult = ref('');

    const scheduleOptions = computed(() => {
      switch (scheduleView.value) {
        case 'teachingClass': return classes.value.map(c => c.className).filter(Boolean);
        case 'teacher': return teachers.value.map(t => t.name).filter(Boolean);
        case 'room': return rooms.value.map(r => r.name).filter(Boolean);
        case 'class':
        default: return students.value.map(s => ((s.studentNo || '') + ' ' + (s.name || '')).trim()).filter(Boolean);
      }
    });
    const showFilterDropdown = ref(false);
    const searchKw = ref('');
    const filteredOptions = computed(() => {
      const kw = searchKw.value.trim().toLowerCase();
      if (!kw) return scheduleOptions.value;
      return scheduleOptions.value.filter(o => o.toLowerCase().includes(kw));
    });
    function selectOption(o) {
      scheduleFilter.value = o;
      searchKw.value = '';
      showFilterDropdown.value = false;
    }
    function softPenalty(score) {
      if (!score) return 0;
      const m = score.match(/\/-?(\d+)soft/);
      return m ? parseInt(m[1]) : 0;
    }
    function renderMarkdown(text) {
      if (!text) return '';
      try {
        if (window.marked && marked.parse) {
          return marked.parse(text);
        }
      } catch (e) {}
      return String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/\n/g, '<br>');
    }
    const filteredItems = computed(() => {
      if (!scheduleFilter.value) return currentItems.value;
      return currentItems.value.filter(it => {
        switch (scheduleView.value) {
          case 'teachingClass': return it.teachingClassName === scheduleFilter.value;
          case 'teacher': return it.teacherName === scheduleFilter.value || it.secondTeacherName === scheduleFilter.value;
          case 'room': return it.room === scheduleFilter.value;
          case 'class':
          default: {
            const stu = students.value.find(s => ((s.studentNo || '') + ' ' + (s.name || '')).trim() === scheduleFilter.value);
            return stu != null && it.className === stu.adminClass;
          }
        }
      });
    });
    const grid = computed(() => {
      const g = {};
      for (let d = 1; d <= 7; d++) { g[d] = {}; periods.forEach(p => g[d][p] = []); }
      filteredItems.value.forEach(it => {
        if (it.dayOfWeek >= 1 && it.dayOfWeek <= 7 && g[it.dayOfWeek] && g[it.dayOfWeek][it.startPeriod] !== undefined) {
          g[it.dayOfWeek][it.startPeriod].push(it);
        }
      });
      return g;
    });
    function resetScheduleFilter() {
      scheduleFilter.value = scheduleOptions.value[0] || '';
      searchKw.value = '';
      showFilterDropdown.value = false;
    }
    watch(scheduleOptions, (opts) => {
      if (opts.length && !opts.includes(scheduleFilter.value)) scheduleFilter.value = opts[0];
    });
    const dayName = d => ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日'][d];
    const calendarInfo = computed(() => {
      const cfg = arrConfig.value[0] || {};
      return (cfg.xn || '2026') + ' 学年第 ' + (cfg.xq || '1') + ' 学期 · 共 ' + (cfg.weeksPerTerm || 18) + ' 周';
    });
    const calendarDays = computed(() => {
      const cfg = arrConfig.value[0] || {};
      const start = cfg.termStartDate || '2026-09-07';
      const weeks = cfg.weeksPerTerm || 18;
      const s = new Date(start + 'T00:00:00');
      const weekdayNames = ['一', '二', '三', '四', '五', '六', '日'];
      const result = [];
      for (let w = 1; w <= weeks; w++) {
        const days = [];
        for (let d = 0; d < 7; d++) {
          const date = new Date(s);
          date.setDate(s.getDate() + (w - 1) * 7 + d);
          const dateStr = date.getFullYear() + '-' + String(date.getMonth() + 1).padStart(2, '0') + '-' + String(date.getDate()).padStart(2, '0');
          const h = holidays.value.find(x => dateStr >= x.startDate && dateStr <= x.endDate);
          days.push({ month: date.getMonth() + 1, day: date.getDate(), weekday: weekdayNames[d], weekend: d >= 5, holiday: !!h, holidayName: h ? h.name : '' });
        }
        result.push({ week: w, days });
      }
      return result;
    });
    function fmtDate(d) { return (d.getMonth() + 1) + '.' + d.getDate(); }
    function weekNote(i) {
      const cfg = arrConfig.value[0] || {};
      const start = cfg.termStartDate || '2026-09-07';
      const s = new Date(start + 'T00:00:00');
      const ws = new Date(s); ws.setDate(s.getDate() + (i - 1) * 7);
      const we = new Date(ws); we.setDate(ws.getDate() + 6);
      const h = holidays.value.find(x => {
        const hs = new Date(x.startDate + 'T00:00:00');
        const he = new Date(x.endDate + 'T00:00:00');
        return ws <= he && we >= hs;
      });
      if (h) return h.name;
      if (i >= 17) return '考试周';
      if (i === 9) return '实训周';
      return '教学周';
    }
    function weekLabel(item) {
      if (!item) return '';
      if (item.weekType === '单周') return '单周';
      if (item.weekType === '双周') return '双周';
      if (item.startWeek && item.endWeek && !(item.startWeek === 1 && item.endWeek === 16)) {
        return item.startWeek + '-' + item.endWeek + '周';
      }
      return '';
    }
    function holidayLabel(item) {
      if (item && item.excludedDates && item.excludedDates.length) {
        return '停课:' + item.excludedDates.map(d => d.slice(5)).join('、');
      }
      return '';
    }
    const coursePalette = [
      { bg: 'linear-gradient(135deg, #bfdbfe, #eff6ff)', border: '#3b82f6' },
      { bg: 'linear-gradient(135deg, #bbf7d0, #f0fdf4)', border: '#22c55e' },
      { bg: 'linear-gradient(135deg, #fed7aa, #fff7ed)', border: '#f97316' },
      { bg: 'linear-gradient(135deg, #ddd6fe, #f5f3ff)', border: '#8b5cf6' },
      { bg: 'linear-gradient(135deg, #a5f3fc, #ecfeff)', border: '#06b6d4' },
      { bg: 'linear-gradient(135deg, #fbcfe8, #fdf2f8)', border: '#ec4899' },
      { bg: 'linear-gradient(135deg, #fde68a, #fefce8)', border: '#eab308' },
      { bg: 'linear-gradient(135deg, #fecaca, #fef2f2)', border: '#ef4444' },
    ];
    function courseStyle(name) {
      let hash = 0;
      const s = name || '';
      for (let i = 0; i < s.length; i++) hash = (hash * 31 + s.charCodeAt(i)) & 0x7fffffff;
      return coursePalette[hash % coursePalette.length];
    }

    async function api(path, options) {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 120000);
      try {
        const resp = await fetch(path, { ...options, signal: controller.signal });
        return await resp.json();
      } finally {
        clearTimeout(timer);
      }
    }
    async function loadOverview() { overview.value = await api('/api/data/overview'); }
    async function loadStudents() { students.value = await api('/api/data/students'); }
    async function loadTeachers() { teachers.value = await api('/api/data/teachers'); }
    async function loadClasses() { classes.value = await api('/api/data/teaching-classes'); }
    async function loadCoursesList() { coursesList.value = await api('/api/data/courses'); }
    function teacherName(tid) {
      if (!tid) return '—';
      const t = teachers.value.find(x => x.id === tid);
      return t ? t.name : '—';
    }
    function majorToDept(major) {
      if (!major) return null;
      if (major.includes('计算机')) return '计算机学院';
      if (major.includes('软件')) return '软件学院';
      if (major.includes('电子信息')) return '电子信息学院';
      if (major.includes('数学')) return '数学学院';
      if (major.includes('英语') || major.includes('外语')) return '外国语学院';
      return null;
    }
    function recommendTeachers(major) {
      const dept = majorToDept(major);
      if (!dept) return '—';
      const list = teachers.value.filter(t => t.department === dept).map(t => t.name);
      return list.length ? list.slice(0, 2).join('、') : '—';
    }
    async function loadTempActs() { tempActs.value = await api('/api/data/temporary-activities'); }
    async function loadPractices() { practices.value = await api('/api/data/practice-tasks'); }
    function openTempActForm(a) {
      if (a) tempActForm.value = { show: true, id: a.id, title: a.title, type: a.type, dayOfWeek: a.dayOfWeek, startPeriod: a.startPeriod, endPeriod: a.endPeriod, room: a.room, description: a.description };
      else tempActForm.value = { show: true, id: null, title: '', type: '停课', dayOfWeek: 1, startPeriod: 1, endPeriod: 2, room: '', description: '' };
    }
    async function saveTempAct() {
      await api('/api/data/temporary-activities', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(tempActForm.value) });
      tempActForm.value.show = false;
      await loadTempActs();
    }
    async function deleteTempAct(a) {
      if (!confirm('确定删除临时活动「' + a.title + '」？')) return;
      await api('/api/data/temporary-activities/' + a.id, { method: 'DELETE' });
      await loadTempActs();
    }
    function openPracticeForm(p) {
      if (p) practiceForm.value = { show: true, id: p.id, type: p.type, name: p.name, className: p.className, startWeek: p.startWeek, endWeek: p.endWeek, description: p.description };
      else practiceForm.value = { show: true, id: null, type: '课程设计', name: '', className: '', startWeek: 1, endWeek: 8, description: '' };
    }
    async function savePractice() {
      await api('/api/data/practice-tasks', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(practiceForm.value) });
      practiceForm.value.show = false;
      await loadPractices();
    }
    async function deletePractice(p) {
      if (!confirm('确定删除实践教学「' + p.name + '」？')) return;
      await api('/api/data/practice-tasks/' + p.id, { method: 'DELETE' });
      await loadPractices();
    }
    function openHolidayForm(h) {
      if (h) holidayForm.value = { show: true, id: h.id, name: h.name, startDate: h.startDate, endDate: h.endDate };
      else holidayForm.value = { show: true, id: null, name: '', startDate: '', endDate: '' };
    }
    async function saveHoliday() {
      await api('/api/data/holidays', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(holidayForm.value) });
      holidayForm.value.show = false;
      await loadHolidays();
    }
    async function deleteHoliday(h) {
      if (!confirm('确定删除节假日「' + h.name + '」？')) return;
      await api('/api/data/holidays/' + h.id, { method: 'DELETE' });
      await loadHolidays();
    }
    function openTermForm() {
      const c = arrConfig.value[0] || {};
      termForm.value = { show: true, id: c.id, xn: c.xn, xq: c.xq, termStartDate: c.termStartDate, weeksPerTerm: c.weeksPerTerm };
    }
    async function saveTermForm() {
      const c = arrConfig.value[0] || {};
      await api('/api/data/arrangement-config', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ ...c, ...termForm.value }) });
      termForm.value.show = false;
      await loadArrConfig();
    }
    async function loadGroups() { groups.value = await api('/api/constraints/groups'); }
    function openGroupForm(g) {
      if (g) {
        groupForm.value = { show: true, id: g.id, name: g.name, description: g.description, version: g.version };
      } else {
        groupForm.value = { show: true, id: null, name: '', description: '', version: 'v1.0' };
      }
    }
    async function saveGroup() {
      const body = { ...groupForm.value };
      if (body.id) {
        const existing = groups.value.find(g => g.id === body.id);
        body.rules = existing ? existing.rules : [];
      }
      await api('/api/constraints/groups', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
      groupForm.value.show = false;
      await loadGroups();
    }
    async function deleteGroup(g) {
      if (!confirm('确定删除约束组「' + g.name + '」？')) return;
      await api('/api/constraints/groups/' + g.id, { method: 'DELETE' });
      await loadGroups();
    }
    function openRuleForm(r) {
      if (r) {
        ruleForm.value = { show: true, id: r.id, name: r.name, code: r.code, type: r.type, description: r.description, weight: r.weight };
      } else {
        ruleForm.value = { show: true, id: null, name: '', code: '', type: '软约束', description: '', weight: 1 };
      }
    }
    async function saveRuleForm() {
      const body = { ...ruleForm.value, enabled: true };
      await api('/api/constraints/rules', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
      ruleForm.value.show = false;
      await loadRules();
    }
    async function saveRule(r) {
      await api('/api/constraints/rules', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(r) });
    }
    async function deleteRule(r) {
      if (!confirm('确定删除规则「' + r.name + '」？')) return;
      await api('/api/constraints/rules/' + r.id, { method: 'DELETE' });
      await loadRules();
      await loadGroups();
    }
    function manageGroupRules(g) {
      groupRuleForm.value = { show: true, groupId: g.id, groupName: g.name, checkedRuleIds: (g.rules || []).map(r => r.id) };
    }
    async function saveGroupRules() {
      const groupId = groupRuleForm.value.groupId;
      const checked = groupRuleForm.value.checkedRuleIds;
      const group = groups.value.find(g => g.id === groupId);
      if (group && group.rules) {
        for (const r of group.rules) {
          if (!checked.includes(r.id)) {
            await api('/api/constraints/groups/' + groupId + '/rules/' + r.id, { method: 'DELETE' });
          }
        }
      }
      await api('/api/constraints/groups/' + groupId + '/rules', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ ruleIds: checked }) });
      groupRuleForm.value.show = false;
      await loadGroups();
    }
    function openArrConfigForm() {
      const c = arrConfig.value[0];
      if (c) {
        arrConfigForm.value = { show: true, id: c.id, daysPerWeek: c.daysPerWeek, morningPeriods: c.morningPeriods, afternoonPeriods: c.afternoonPeriods, eveningPeriods: c.eveningPeriods, arrangeSaturday: !!c.arrangeSaturday, arrangeSunday: !!c.arrangeSunday };
      }
    }
    async function saveArrConfig() {
      const c = arrConfig.value[0];
      if (c) {
        await api('/api/data/arrangement-config', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ ...c, ...arrConfigForm.value }) });
      }
      arrConfigForm.value.show = false;
      await loadArrConfig();
    }
    function openTeacherForm(t) {
      teacherForm.value = { show: true, id: t.id, name: t.name, maxHoursPerWeek: t.maxHoursPerWeek, preferredTimes: t.preferredTimes || '', avoidTimes: t.avoidTimes || '' };
    }
    async function saveTeacher() {
      await api('/api/data/sync/teacher', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify([teacherForm.value]) });
      teacherForm.value.show = false;
      await loadTeachers();
    }
    async function loadRules() { rules.value = await api('/api/constraints/rules'); }
    async function loadRooms() { rooms.value = await api('/api/data/classrooms'); }
    async function loadHolidays() { holidays.value = await api('/api/data/holidays'); }
    async function loadArrConfig() { arrConfig.value = await api('/api/data/arrangement-config'); }
    async function loadDcSchema() {
      const r = await api('/api/data-center/schema');
      dcFields.value = r.fields || {};
      const m = {};
      for (const f in dcFields.value) m[f] = f;
      dcMapping.value = m;
    }
    async function pullData(source) {
      const entities = ['teacher', 'course', 'classroom', 'timeslot'];
      const results = [];
      for (const e of entities) {
        const r = await api('/api/data/sync/' + e + '?source=' + source);
        results.push(r.message || (r.success ? '成功' : '失败'));
      }
      pullResult.value = '拉取完成：' + results.join('；');
      await loadOverview();
      await loadTeachers();
      await loadRooms();
    }
    async function doExport() {
      const mappings = Object.keys(dcMapping.value).map(k => ({ source: k, target: dcMapping.value[k] }));
      const r = await api('/api/data-center/export', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ tableName: dcTable.value, format: dcFormat.value, mappings })
      });
      dcResult.value = r;
    }
    async function switchTab(name) {
      tab.value = name;
      if (name === 'students') await loadStudents();
      else if (name === 'teachers') await loadTeachers();
      else if (name === 'courses') { await loadTeachers(); await loadCoursesList(); }
      else if (name === 'classes') await loadClasses();
      else if (name === 'constraints') { await loadGroups(); await loadRules(); await loadArrConfig(); }
      else if (name === 'rooms') await loadRooms();
      else if (name === 'calendar') await loadArrConfig();
      else if (name === 'datacenter') await loadDcSchema();
      else if (name === 'tempact') await loadTempActs();
      else if (name === 'practice') await loadPractices();
    }
    async function viewStudents(c) {
      const list = await api('/api/data/teaching-classes/' + c.id + '/students');
      studentModal.value = { show: true, title: c.className, list: list || [] };
    }
    function closeModal() {
      studentModal.value.show = false;
    }

    async function runScheduling() {
      running.value = true;
      evaluation.value = '';
      try {
        const r = await api('/api/scheduling/run', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(selectedGroupId.value ? { groupId: selectedGroupId.value } : {}) });
        if (r.success) {
          schemes.value = r.schemes;
          selectedScheme.value = r.selectedScheme;
          const cur = r.schemes.find(s => s.name === r.selectedScheme);
          currentItems.value = cur ? cur.items : [];
          currentScore.value = cur ? (cur.violations + ' | ' + cur.score) : '';
          messages.value.push({ role: 'ai', text: '✅ ' + (r.message || '已生成 3 套排课方案') + '，默认选中 ' + r.selectedScheme + '，可点击切换或让 AI 评估' });
        } else {
          messages.value.push({ role: 'ai', text: '❌ ' + (r.error || '排课失败'), error: true });
        }
      } catch (e) {
        messages.value.push({ role: 'ai', text: '❌ 排课请求失败，请稍后重试', error: true });
      } finally { running.value = false; scrollBottom(); }
    }

    async function continueSchedule() {
      const r = await api('/api/scheduling/continue', { method: 'POST' });
      if (r.success) {
        currentItems.value = r.items;
        currentScore.value = (r.violations || '') + ' | ' + (r.score || '');
        messages.value.push({ role: 'ai', text: '✅ ' + r.message });
      } else {
        messages.value.push({ role: 'ai', text: '❌ ' + (r.error || '沿用失败'), error: true });
      }
      scrollBottom();
    }

    async function selectScheme(name) {
      const r = await api('/api/scheduling/select', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name }) });
      if (r.success) {
        selectedScheme.value = name;
        currentItems.value = r.items;
        currentScore.value = r.violations + ' | ' + r.score;
      }
    }
    async function confirmScheme(name) {
      const r = await api('/api/scheduling/confirm', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name }) });
      if (r.success) {
        confirmedScheme.value = name;
        selectedScheme.value = name;
        currentItems.value = r.items;
        currentScore.value = r.violations + ' | ' + r.score;
        messages.value.push({ role: 'ai', text: '✅ ' + r.message });
      } else {
        messages.value.push({ role: 'ai', text: '❌ ' + (r.error || '确认失败'), error: true });
      }
      scrollBottom();
    }

    async function evaluateSchemes() {
      evaluating.value = true;
      let content = '';
      schemes.value.forEach(s => {
        content += s.name + '（' + s.focus + '）：' + s.violations + '，得分 ' + s.score + '；';
        content += s.metrics.map(m => m.name + ' ' + m.value).join('，') + '\n';
      });
      try {
        const r = await api('/api/scheduling/evaluate', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ content }) });
        messages.value.push({ role: 'ai', text: '🤖 方案评估：\n' + (r.evaluation || '评估失败') });
      } finally { evaluating.value = false; scrollBottom(); }
    }

    function onDragStart(ev, item) { draggingItem.value = item; ev.dataTransfer.effectAllowed = 'move'; }
    async function onDrop(ev, day, period) {
      dropTarget.value = '';
      if (!draggingItem.value) return;
      const item = draggingItem.value;
      if (item.dayOfWeek === day && item.startPeriod === period) return;
      const r = await api('/api/scheduling/adjust', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ assignmentId: item.id, newDayOfWeek: day, newStartPeriod: period }) });
      if (r.success) { currentItems.value = r.items; currentScore.value = r.violations + ' | ' + r.score; messages.value.push({ role: 'ai', text: '✅ ' + r.message }); }
      else { messages.value.push({ role: 'ai', text: '❌ ' + r.error, error: true }); }
      draggingItem.value = null;
      scrollBottom();
    }

    async function send() {
      const msg = input.value.trim();
      if (!msg) return;
      input.value = '';
      messages.value.push({ role: 'user', text: msg });
      aiThinking.value = true;
      scrollBottom();
      try {
        if (/重新.*排课|一键排课|重新排/.test(msg)) {
          const r = await api('/api/scheduling/run', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(selectedGroupId.value ? { groupId: selectedGroupId.value } : {}) });
          if (r.success) {
            schemes.value = r.schemes; selectedScheme.value = r.selectedScheme;
            const cur = r.schemes.find(s => s.name === r.selectedScheme);
            currentItems.value = cur ? cur.items : [];
            messages.value.push({ role: 'ai', text: '✅ 已重新生成 3 套方案' });
          } else { messages.value.push({ role: 'ai', text: '❌ ' + (r.error || '排课失败'), error: true }); }
        } else {
          const r = await api('/api/scheduling/chat-adjust', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ message: msg }) });
          if (r.success) { currentItems.value = r.items; messages.value.push({ role: 'ai', text: '✅ ' + r.message }); }
          else { messages.value.push({ role: 'ai', text: '❌ ' + (r.error || '调课失败'), error: true }); }
        }
      } finally { aiThinking.value = false; scrollBottom(); }
    }
    function sendQuick(q) { input.value = q; }
    function scrollBottom() { nextTick(() => { const box = document.querySelector('.chat-messages'); if (box) box.scrollTop = box.scrollHeight; }); }
    async function loadChatHistory() {
      const cfg = arrConfig.value[0] || {};
      const xn = cfg.xn || '2026';
      const xq = cfg.xq || '1';
      try {
        const r = await api(`/api/data/chat-history?xn=${xn}&xq=${xq}`);
        loadingHistory.value = true;
        messages.value = (r || []).map(h => ({ role: h.role, text: h.content, _saved: true }));
        loadingHistory.value = false;
      } catch (e) {}
    }
    watch(messages, (newMsgs) => {
      if (loadingHistory.value) return;
      const last = newMsgs[newMsgs.length - 1];
      if (last && !last._saved) {
        last._saved = true;
        const cfg = arrConfig.value[0] || {};
        api('/api/data/chat-history', { method: 'POST', headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ xn: cfg.xn || '2026', xq: cfg.xq || '1', role: last.role, content: last.text }) });
      }
    }, { deep: true });

    loadOverview();
    loadTeachers();
    loadStudents();
    loadClasses();
    loadRooms();
    loadHolidays();
    loadSchemesIfAny();
    loadGroups();
    loadArrConfig().then(() => loadChatHistory());
    async function loadSchemesIfAny() {
      const r = await api('/api/scheduling/schemes');
      if (r.success && r.schemes && r.schemes.length) {
        schemes.value = r.schemes;
        selectedScheme.value = r.selectedScheme;
        const cur = r.schemes.find(s => s.name === r.selectedScheme);
        currentItems.value = cur ? cur.items : [];
        currentScore.value = cur ? (cur.violations + ' | ' + cur.score) : '';
      }
    }

    return {
      tab, schemes, selectedScheme, currentItems, currentScore, evaluation, evaluating,
      messages, input, running, aiThinking, dropTarget, periods, quickMsgs, grid, dayName, scheduleView, scheduleFilter, scheduleOptions, resetScheduleFilter, showFilterDropdown, searchKw, filteredOptions, selectOption, softPenalty, renderMarkdown, calendarInfo, calendarDays, holidayLabel,
      overview, students, teachers, classes, coursesList, teacherName, recommendTeachers, groups, rules, rooms, holidays, studentModal, weekLabel, courseStyle, arrConfig,
      dcFields, dcMapping, dcTable, dcFormat, dcResult, doExport, pullResult, pullData,
      switchTab, runScheduling, selectScheme, confirmScheme, evaluateSchemes, continueSchedule, onDragStart, onDrop, send, sendQuick, viewStudents, closeModal, confirmedScheme,
      groupForm, selectedGroupId, ruleForm, groupRuleForm, arrConfigForm, teacherForm,
      tempActs, practices, tempActForm, practiceForm,
      openGroupForm, saveGroup, deleteGroup, openRuleForm, saveRuleForm, saveRule, deleteRule, manageGroupRules, saveGroupRules, openArrConfigForm, saveArrConfig, openTeacherForm, saveTeacher,
      openTempActForm, saveTempAct, deleteTempAct, openPracticeForm, savePractice, deletePractice, holidayForm, openHolidayForm, saveHoliday, deleteHoliday, termForm, openTermForm, saveTermForm
    };
  }
}).mount('#app');
