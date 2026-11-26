const db = require('../models/database');
const rows = async (sql, params = []) => { const [result] = await db.query(sql, params); return result; };
const row = async (sql, params = []) => { const result = await rows(sql, params); return result[0] || null; };
const count = async (sql, params = []) => { const item = await row(sql, params); return Number(item?.total || 0); };

async function dashboard() {
  const [pesticideCount, knowledgeCount, pendingQuestions, unreadAlerts, lowToxicityCount] = await Promise.all([
    count('SELECT COUNT(*) total FROM pesticide'), count('SELECT COUNT(*) total FROM pest_knowledge'),
    count("SELECT COUNT(*) total FROM question WHERE status='待解答'"), count('SELECT COUNT(*) total FROM alert WHERE is_read=FALSE'),
    count("SELECT COUNT(*) total FROM pesticide WHERE toxicity='低毒'")
  ]);
  const [categories, recentAlerts, recentQuestions, news] = await Promise.all([
    rows('SELECT category name, COUNT(*) value FROM pesticide GROUP BY category ORDER BY value DESC'),
    rows('SELECT * FROM alert ORDER BY issued_at DESC LIMIT 5'),
    rows('SELECT q.*, e.name expert_name FROM question q LEFT JOIN expert e ON e.id=q.expert_id ORDER BY q.created_at DESC LIMIT 5'),
    rows('SELECT * FROM news ORDER BY published_at DESC,id DESC LIMIT 4')
  ]);
  return { pesticideCount, knowledgeCount, pendingQuestions, unreadAlerts, lowToxicityCount, categories, recentAlerts, recentQuestions, news };
}
function searchWhere(query, category, fields) { const clauses = ['1=1']; const params = []; if (query?.trim()) { clauses.push(`(${fields.map(f => `${f} LIKE ?`).join(' OR ')})`); fields.forEach(() => params.push(`%${query.trim()}%`)); } if (category?.trim()) { clauses.push('category=?'); params.push(category.trim()); } return { sql: clauses.join(' AND '), params }; }
async function listPesticides({ q, category }) { const w = searchWhere(q, category, ['name','active_ingredient','crops','target_pests']); return rows(`SELECT * FROM pesticide WHERE ${w.sql} ORDER BY id`, w.params); }
async function listKnowledge({ q, category, crop }) { const w = searchWhere(q, category, ['title','symptoms','prevention','treatment']); if (crop?.trim()) { w.sql += ' AND crop LIKE ?'; w.params.push(`%${crop.trim()}%`); } return rows(`SELECT * FROM pest_knowledge WHERE ${w.sql} ORDER BY id DESC`, w.params); }
const pesticideStats = async () => rows("SELECT category name, COUNT(*) value FROM pesticide GROUP BY category ORDER BY value DESC");
const knowledgeStats = async () => rows("SELECT category name, COUNT(*) value FROM pest_knowledge GROUP BY category ORDER BY value DESC");
const listAlerts = () => rows('SELECT * FROM alert ORDER BY issued_at DESC');
const listQuestions = () => rows('SELECT q.*, e.name expert_name, e.specialty FROM question q LEFT JOIN expert e ON e.id=q.expert_id ORDER BY q.created_at DESC');
const listExperts = () => rows('SELECT * FROM expert ORDER BY available DESC,id');
const listNews = () => rows('SELECT * FROM news ORDER BY published_at DESC,id DESC');
const listUsage = () => rows('SELECT u.*, p.name pesticide_name, p.active_ingredient FROM usage_record u JOIN pesticide p ON p.id=u.pesticide_id ORDER BY u.used_on DESC,u.id DESC');
const usageOne = async id => row('SELECT u.*, p.name pesticide_name, p.active_ingredient FROM usage_record u JOIN pesticide p ON p.id=u.pesticide_id WHERE u.id=?', [id]);
async function insert(table, payload, columns) { const values = columns.map(c => payload[c] ?? ''); const marks = columns.map(() => '?').join(','); const result = await db.query(`INSERT INTO ${table} (${columns.join(',')}) VALUES (${marks})`, values); return row(`SELECT * FROM ${table} WHERE id=?`, [result[0].insertId]); }
async function updateById(table, id, payload, columns) { const values = columns.map(c => payload[c] ?? ''); const sets = columns.map(c => `${c}=?`).join(','); const [result] = await db.query(`UPDATE ${table} SET ${sets} WHERE id=?`, [...values, id]); return result.affectedRows ? row(`SELECT * FROM ${table} WHERE id=?`, [id]) : null; }
async function deleteById(table, id) { const [result] = await db.query(`DELETE FROM ${table} WHERE id=?`, [id]); return result.affectedRows > 0; }
module.exports = { db, rows, row, count, dashboard, listPesticides, listKnowledge, pesticideStats, knowledgeStats, listAlerts, listQuestions, listExperts, listNews, listUsage, usageOne, insert, updateById, deleteById };
