const byId = id => document.getElementById(id);
const labels = {TODO:'To do',IN_PROGRESS:'In progress',DONE:'Done',LOW:'Low',MEDIUM:'Medium',HIGH:'High'};
let editingId = null;
let busy = false;
let today = '';

function node(tag, text, className) {
  const element = document.createElement(tag);
  if (text !== undefined) element.textContent = text;
  if (className) element.className = className;
  return element;
}
function message(text, error = false) {
  byId('message').textContent = text;
  byId('message').className = error ? 'error' : 'notice';
}
async function request(path, options = {}) {
  const response = await fetch(path, {...options,headers:{'Content-Type':'application/json',...options.headers}});
  const text = await response.text();
  let data;
  try { data = text ? JSON.parse(text) : null; }
  catch { throw new Error('The server returned an invalid response.'); }
  if (!response.ok) throw new Error(data?.message || `Request failed (${response.status}).`);
  return data;
}
function resetForm() {
  editingId = null;
  byId('task-form').reset();
  byId('form-heading').textContent = 'New study task';
  byId('cancel').hidden = true;
}
function payload(task) {
  return {title:task.title,course:task.course,notes:task.notes,dueDate:task.dueDate,priority:task.priority,status:task.status};
}
async function load() {
  const params = new URLSearchParams();
  if (byId('search').value.trim()) params.set('q',byId('search').value.trim());
  if (byId('filter-status').value) params.set('status',byId('filter-status').value);
  if (byId('filter-priority').value) params.set('priority',byId('filter-priority').value);
  if (byId('only-overdue').checked) params.set('overdue','true');
  const [tasks, summary] = await Promise.all([request(`api/tasks?${params}`),request('api/tasks/summary')]);
  today = summary.today;
  for (const id of ['total','open','completed','overdue']) byId(id).textContent = String(summary[id]);
  byId('count').textContent = `${tasks.length} task${tasks.length === 1 ? '' : 's'} in this view · earliest deadlines first`;
  byId('tasks').replaceChildren();
  if (!tasks.length) byId('tasks').append(node('p','No tasks match this view. Add a task or change the filters.','empty'));
  for (const task of tasks) {
    const late = task.status !== 'DONE' && task.dueDate && task.dueDate < today;
    const card = node('article',undefined,`task ${task.status === 'DONE' ? 'completed' : ''}`);
    card.dataset.id = String(task.id);
    card.append(node('span',task.course,'badge'),node('h3',task.title),node('p',task.notes || 'No notes','muted'));
    card.append(node('p',`${labels[task.status]} · ${labels[task.priority]} priority · ${task.dueDate || 'No due date'}${late ? ' · Overdue' : ''}`,late ? 'late task-status' : 'task-status'));
    const actions = node('div',undefined,'actions');
    for (const [label,handler,style] of [
      [task.status === 'DONE' ? 'Reopen' : 'Complete',()=>run(async()=>{
        const latest = await request(`api/tasks/${task.id}`);
        await request(`api/tasks/${task.id}`,{method:'PUT',body:JSON.stringify({...payload(latest),status:latest.status === 'DONE' ? 'TODO' : 'DONE'})});
      },'Task progress saved.'),'secondary'],
      ['Edit',()=>run(async()=>{
        const latest = await request(`api/tasks/${task.id}`);
        editingId = latest.id;
        for (const id of ['title','course','notes','priority','status']) byId(id).value = latest[id];
        byId('due-date').value = latest.dueDate || '';
        byId('form-heading').textContent = 'Edit study task';
        byId('cancel').hidden = false;
        byId('title').focus();
      },'Editing task.'),'secondary'],
      ['Delete',()=>{
        if (confirm(`Delete “${task.title}”?`)) run(async()=>{
          await request(`api/tasks/${task.id}`,{method:'DELETE'});
          if (editingId === task.id) resetForm();
        },'Task deleted.');
      },'danger']
    ]) {
      const button = node('button',label,style);
      button.type = 'button';button.addEventListener('click',handler);actions.append(button);
    }
    card.append(actions);byId('tasks').append(card);
  }
}
async function run(action, success = 'Connected. Your changes are saved in the database.') {
  if (busy) return;
  busy = true;
  document.querySelectorAll('button').forEach(button=>button.disabled=true);
  try { await action();await load();message(success); }
  catch (error) { message(error.message,true); }
  finally { busy=false;document.querySelectorAll('button').forEach(button=>button.disabled=false); }
}
byId('task-form').addEventListener('submit',event=>{
  event.preventDefault();
  const title=byId('title').value.trim();const course=byId('course').value.trim();
  if (!title || !course) return message('Enter both a task title and a course.',true);
  const input={title,course,notes:byId('notes').value.trim(),dueDate:byId('due-date').value || null,priority:byId('priority').value,status:byId('status').value};
  run(async()=>{
    await request(editingId ? `api/tasks/${editingId}` : 'api/tasks',{method:editingId ? 'PUT' : 'POST',body:JSON.stringify(input)});
    resetForm();
  },'Task saved to the database.');
});
byId('cancel').addEventListener('click',resetForm);
byId('filters').addEventListener('submit',event=>{event.preventDefault();run(async()=>{},'Filters applied.');});
byId('clear-filters').addEventListener('click',()=>{byId('filters').reset();run(async()=>{},'Filters cleared.');});
byId('refresh').addEventListener('click',()=>run(async()=>{},'Latest tasks loaded.'));
run(async()=>{});
