import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
} from 'recharts'

function TrafficChart({ data }) {
  return (
    <ResponsiveContainer width="100%" height="100%">
      <AreaChart data={data}>
        <defs>
          <linearGradient
            id="successGradient"
            x1="0"
            y1="0"
            x2="0"
            y2="1"
          >
            <stop offset="0%" stopColor="#247F88" stopOpacity={0.25} />
            <stop offset="95%" stopColor="#247F88" stopOpacity={0} />
          </linearGradient>

          <linearGradient
            id="failureGradient"
            x1="0"
            y1="0"
            x2="0"
            y2="1"
          >
            <stop offset="0%" stopColor="#D95757" stopOpacity={0.2} />
            <stop offset="95%" stopColor="#D95757" stopOpacity={0} />
          </linearGradient>
        </defs>

        <CartesianGrid
          stroke="#30393A"
          strokeDasharray="3 5"
          vertical={false}
        />

        <XAxis
          dataKey="time"
          axisLine={false}
          tickLine={false}
          tick={{ fill: '#929B9B', fontSize: 11 }}
          dy={10}
        />

        <Tooltip
          contentStyle={{
            background: '#1C2225',
            border: '1px solid #30393A',
            borderRadius: '8px',
            color: '#E8E5DF',
          }}
        />

        <Area
          type="monotone"
          dataKey="requests"
          stroke="#247F88"
          strokeWidth={2}
          fill="url(#successGradient)"
        />

        <Area
          type="monotone"
          dataKey="failures"
          stroke="#D95757"
          strokeWidth={2}
          fill="url(#failureGradient)"
        />
      </AreaChart>
    </ResponsiveContainer>
  )
}

export default TrafficChart
