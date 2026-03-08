import { PieChart, Pie, Cell, Tooltip, ResponsiveContainer, Legend } from 'recharts';

/**
 * Budget Donut Chart component using Recharts.
 * Visualizes the AI-generated budget breakdown across
 * transport, food, and activities categories.
 *
 * Data Flow:
 *   TripView -> BudgetDonutChart (receives budgetBreakdown prop)
 */

const COLORS = ['#6366f1', '#10b981', '#f59e0b']; // indigo, emerald, amber
const LABELS = ['Transport', 'Food', 'Activities'];

function BudgetDonutChart({ budgetBreakdown }) {
  if (!budgetBreakdown) return null;

  const data = [
    { name: 'Transport', value: budgetBreakdown.transport || 0 },
    { name: 'Food', value: budgetBreakdown.food || 0 },
    { name: 'Activities', value: budgetBreakdown.activities || 0 },
  ];

  const total = data.reduce((sum, d) => sum + d.value, 0);

  const CustomTooltip = ({ active, payload }) => {
    if (active && payload && payload.length) {
      const item = payload[0];
      const pct = total > 0 ? ((item.value / total) * 100).toFixed(1) : 0;
      return (
        <div className="bg-slate-800 border border-slate-700 px-4 py-2 rounded-lg shadow-xl">
          <p className="text-sm font-medium text-white">{item.name}</p>
          <p className="text-sm text-slate-400">
            ${item.value.toFixed(2)} ({pct}%)
          </p>
        </div>
      );
    }
    return null;
  };

  const renderLegend = (props) => {
    const { payload } = props;
    return (
      <div className="flex flex-wrap justify-center gap-4 mt-4">
        {payload.map((entry, index) => (
          <div key={`legend-${index}`} className="flex items-center gap-2">
            <div
              className="w-3 h-3 rounded-full"
              style={{ backgroundColor: entry.color }}
            />
            <span className="text-sm text-slate-300">{entry.value}</span>
            <span className="text-sm text-slate-500">${data[index].value.toFixed(0)}</span>
          </div>
        ))}
      </div>
    );
  };

  return (
    <div className="bg-slate-800/50 border border-slate-700/50 rounded-2xl p-6">
      <h3 className="text-lg font-semibold text-white mb-4 text-center">Budget Breakdown</h3>
      <ResponsiveContainer width="100%" height={300}>
        <PieChart>
          <Pie
            data={data}
            cx="50%"
            cy="50%"
            innerRadius={70}
            outerRadius={110}
            paddingAngle={4}
            dataKey="value"
            stroke="none"
          >
            {data.map((entry, index) => (
              <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
            ))}
          </Pie>
          <Tooltip content={<CustomTooltip />} />
          <Legend content={renderLegend} />
        </PieChart>
      </ResponsiveContainer>
      {/* Center label */}
      <div className="text-center -mt-2">
        <p className="text-2xl font-bold text-white">${total.toFixed(0)}</p>
        <p className="text-sm text-slate-400">Total Budget</p>
      </div>
    </div>
  );
}

export default BudgetDonutChart;
