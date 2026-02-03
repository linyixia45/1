import { Card, CardContent, CardHeader, CardTitle } from "@/app/components/ui/card";
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from "recharts";

interface Transaction {
  id: string;
  type: "income" | "expense";
  amount: number;
  category: string;
  date: string;
  note: string;
}

interface MonthlyTrendChartProps {
  transactions: Transaction[];
}

export function MonthlyTrendChart({ transactions }: MonthlyTrendChartProps) {
  // Get last 7 days
  const last7Days = Array.from({ length: 7 }, (_, i) => {
    const date = new Date();
    date.setDate(date.getDate() - (6 - i));
    return date;
  });

  const chartData = last7Days.map(date => {
    const dateStr = date.toDateString();
    const dayTransactions = transactions.filter(t => 
      new Date(t.date).toDateString() === dateStr
    );

    const income = dayTransactions
      .filter(t => t.type === "income")
      .reduce((sum, t) => sum + t.amount, 0);

    const expense = dayTransactions
      .filter(t => t.type === "expense")
      .reduce((sum, t) => sum + t.amount, 0);

    return {
      date: `${date.getMonth() + 1}/${date.getDate()}`,
      收入: income,
      支出: expense,
    };
  });

  return (
    <Card>
      <CardHeader>
        <CardTitle>近7天趋势</CardTitle>
      </CardHeader>
      <CardContent>
        <ResponsiveContainer width="100%" height={300}>
          <LineChart data={chartData}>
            <CartesianGrid strokeDasharray="3 3" />
            <XAxis dataKey="date" />
            <YAxis />
            <Tooltip formatter={(value: number) => `¥${value.toFixed(2)}`} />
            <Legend />
            <Line type="monotone" dataKey="收入" stroke="#10b981" strokeWidth={2} />
            <Line type="monotone" dataKey="支出" stroke="#ef4444" strokeWidth={2} />
          </LineChart>
        </ResponsiveContainer>
      </CardContent>
    </Card>
  );
}
