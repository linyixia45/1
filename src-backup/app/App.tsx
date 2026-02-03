import { useState, useEffect } from "react";
import { AddTransactionDialog } from "@/app/components/AddTransactionDialog";
import { SmartImportDialog } from "@/app/components/SmartImportDialog";
import { TransactionList } from "@/app/components/TransactionList";
import { StatisticsCards } from "@/app/components/StatisticsCards";
import { CategoryChart } from "@/app/components/CategoryChart";
import { MonthlyTrendChart } from "@/app/components/MonthlyTrendChart";
import { ExportButton } from "@/app/components/ExportButton";
import { ImportButton } from "@/app/components/ImportButton";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/app/components/ui/tabs";
import { Wallet, Sparkles } from "lucide-react";
import { Toaster } from "@/app/components/ui/sonner";
import { toast } from "sonner";

interface Transaction {
  id: string;
  type: "income" | "expense";
  amount: number;
  category: string;
  date: string;
  note: string;
}

// Mock initial data
const mockTransactions: Transaction[] = [
  {
    id: "1",
    type: "expense",
    amount: 35.50,
    category: "餐饮",
    date: new Date().toISOString(),
    note: "午餐"
  },
  {
    id: "2",
    type: "expense",
    amount: 12.00,
    category: "交通",
    date: new Date(Date.now() - 3600000).toISOString(),
    note: "地铁"
  },
  {
    id: "3",
    type: "income",
    amount: 5000.00,
    category: "工资",
    date: new Date(Date.now() - 86400000).toISOString(),
    note: "月薪"
  },
  {
    id: "4",
    type: "expense",
    amount: 299.00,
    category: "购物",
    date: new Date(Date.now() - 86400000 * 2).toISOString(),
    note: "买衣服"
  },
  {
    id: "5",
    type: "expense",
    amount: 80.00,
    category: "娱乐",
    date: new Date(Date.now() - 86400000 * 3).toISOString(),
    note: "电影票"
  }
];

export default function App() {
  const [transactions, setTransactions] = useState<Transaction[]>([]);

  useEffect(() => {
    // Load from localStorage
    const saved = localStorage.getItem("transactions");
    if (saved) {
      setTransactions(JSON.parse(saved));
    } else {
      setTransactions(mockTransactions);
    }
  }, []);

  useEffect(() => {
    // Save to localStorage
    if (transactions.length > 0) {
      localStorage.setItem("transactions", JSON.stringify(transactions));
    }
  }, [transactions]);

  const handleAddTransaction = (transaction: Omit<Transaction, "id">) => {
    const newTransaction: Transaction = {
      ...transaction,
      id: Date.now().toString(),
    };
    setTransactions([newTransaction, ...transactions]);
  };

  const handleDeleteTransaction = (id: string) => {
    setTransactions(transactions.filter(t => t.id !== id));
  };

  const handleImport = (importedTransactions: Transaction[]) => {
    setTransactions(importedTransactions);
  };

  const handleAddMultipleTransactions = (newTransactions: Omit<Transaction, "id">[]) => {
    const transactionsWithIds: Transaction[] = newTransactions.map((t, index) => ({
      ...t,
      id: `${Date.now()}-${index}`,
    }));
    setTransactions([...transactionsWithIds, ...transactions]);
  };

  // Calculate statistics
  const totalIncome = transactions
    .filter(t => t.type === "income")
    .reduce((sum, t) => sum + t.amount, 0);

  const totalExpense = transactions
    .filter(t => t.type === "expense")
    .reduce((sum, t) => sum + t.amount, 0);

  const balance = totalIncome - totalExpense;

  // Sort transactions by date (newest first)
  const sortedTransactions = [...transactions].sort(
    (a, b) => new Date(b.date).getTime() - new Date(a.date).getTime()
  );

  return (
    <div className="min-h-screen bg-background">
      {/* Header */}
      <header className="border-b sticky top-0 bg-background z-10">
        <div className="container mx-auto px-4 py-4">
          <div className="flex items-center gap-2">
            <Wallet className="h-6 w-6 text-primary" />
            <h1>智能记账</h1>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="container mx-auto px-4 py-6 pb-24">
        <div className="space-y-6">
          {/* Statistics */}
          <StatisticsCards 
            totalIncome={totalIncome}
            totalExpense={totalExpense}
            balance={balance}
          />

          {/* Tabs for different views */}
          <Tabs defaultValue="transactions" className="w-full">
            <TabsList className="grid w-full grid-cols-3">
              <TabsTrigger value="transactions">明细</TabsTrigger>
              <TabsTrigger value="category">分类</TabsTrigger>
              <TabsTrigger value="trends">趋势</TabsTrigger>
            </TabsList>
            
            <TabsContent value="transactions" className="mt-6">
              <TransactionList 
                transactions={sortedTransactions}
                onDeleteTransaction={handleDeleteTransaction}
              />
            </TabsContent>

            <TabsContent value="category" className="mt-6">
              <CategoryChart transactions={transactions} />
            </TabsContent>

            <TabsContent value="trends" className="mt-6">
              <MonthlyTrendChart transactions={transactions} />
            </TabsContent>
          </Tabs>
        </div>
      </main>

      {/* Floating Action Buttons */}
      <div className="fixed bottom-8 right-8 flex flex-col gap-3 items-end">
        {/* Smart Import Button */}
        <div className="group relative">
          <span className="absolute right-full mr-3 top-1/2 -translate-y-1/2 px-2 py-1 bg-popover text-popover-foreground text-sm rounded-md shadow-md opacity-0 group-hover:opacity-100 transition-opacity whitespace-nowrap pointer-events-none">
            智能识别订单
          </span>
          <SmartImportDialog onAddTransactions={handleAddMultipleTransactions} />
        </div>
        
        {/* Add Transaction Button */}
        <div className="group relative">
          <span className="absolute right-full mr-3 top-1/2 -translate-y-1/2 px-2 py-1 bg-popover text-popover-foreground text-sm rounded-md shadow-md opacity-0 group-hover:opacity-100 transition-opacity whitespace-nowrap pointer-events-none">
            手动记账
          </span>
          <AddTransactionDialog onAddTransaction={handleAddTransaction} />
        </div>
      </div>

      {/* Import and Export Buttons */}
      <div className="fixed bottom-8 left-8 flex gap-3">
        <ImportButton onImport={handleImport} />
        <ExportButton transactions={transactions} />
      </div>

      {/* Toaster */}
      <Toaster />
    </div>
  );
}