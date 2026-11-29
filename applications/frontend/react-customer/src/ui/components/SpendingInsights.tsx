import { useMemo } from 'react';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts';

type SpendingPoint = { month: string; incomeMinor: number; spendingMinor: number };
const demo: SpendingPoint[] = [
  { month: 'Jun', incomeMinor: 285000, spendingMinor: 173500 },
  { month: 'Jul', incomeMinor: 292000, spendingMinor: 188200 },
  { month: 'Aug', incomeMinor: 301000, spendingMinor: 181700 },
  { month: 'Sep', incomeMinor: 298000, spendingMinor: 196400 },
  { month: 'Oct', incomeMinor: 315000, spendingMinor: 205100 },
  { month: 'Nov', incomeMinor: 320000, spendingMinor: 192300 }
];
export function SpendingInsights({ points = demo }: { points?: SpendingPoint[] }) {
  const totals = useMemo(() => points.reduce((a, p) => ({ income: a.income + p.incomeMinor, spend: a.spend + p.spendingMinor }), { income: 0, spend: 0 }), [points]);
  const format = (minor: number) => `€${(minor / 100).toLocaleString(undefined, { maximumFractionDigits: 0 })}`;
  return <section className="surface" aria-label="Spending insights">
    <p className="eyebrow">FINANCIAL WELLNESS · ILLUSTRATIVE DATA</p><h2>Cash-flow overview</h2>
    <div className="insight-summary"><article><small>Income</small><strong>{format(totals.income)}</strong></article><article><small>Spending</small><strong>{format(totals.spend)}</strong></article><article><small>Net</small><strong>{format(totals.income - totals.spend)}</strong></article></div>
    <div style={{ width: '100%', height: 260 }}><ResponsiveContainer><BarChart data={points}><CartesianGrid strokeDasharray="3 3"/><XAxis dataKey="month"/><YAxis tickFormatter={(v: number) => `€${Math.round(v / 1000) / 10}k`}/><Tooltip formatter={(v) => format(Number(v))}/><Bar dataKey="incomeMinor" name="Income" fill="#287c70" radius={[5,5,0,0]}/><Bar dataKey="spendingMinor" name="Spending" fill="#d89b50" radius={[5,5,0,0]}/></BarChart></ResponsiveContainer></div>
    <small>Sample values for UI demonstration only; connect to an authorized analytics projection before use with customer data.</small>
  </section>;
}
