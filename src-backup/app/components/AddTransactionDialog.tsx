import { useState } from "react";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from "@/app/components/ui/dialog";
import { Button } from "@/app/components/ui/button";
import { Input } from "@/app/components/ui/input";
import { Label } from "@/app/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/app/components/ui/select";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/app/components/ui/tabs";
import { Plus } from "lucide-react";

interface Transaction {
  id: string;
  type: "income" | "expense";
  amount: number;
  category: string;
  date: string;
  note: string;
}

interface AddTransactionDialogProps {
  onAddTransaction: (transaction: Omit<Transaction, "id">) => void;
}

const expenseCategories = [
  "餐饮",
  "交通",
  "购物",
  "娱乐",
  "医疗",
  "住房",
  "教育",
  "其他"
];

const incomeCategories = [
  "工资",
  "奖金",
  "投资",
  "兼职",
  "其他"
];

export function AddTransactionDialog({ onAddTransaction }: AddTransactionDialogProps) {
  const [open, setOpen] = useState(false);
  const [type, setType] = useState<"income" | "expense">("expense");
  const [amount, setAmount] = useState("");
  const [category, setCategory] = useState("");
  const [note, setNote] = useState("");

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    
    if (!amount || !category) return;

    onAddTransaction({
      type,
      amount: parseFloat(amount),
      category,
      date: new Date().toISOString(),
      note,
    });

    // Reset form
    setAmount("");
    setCategory("");
    setNote("");
    setOpen(false);
  };

  const categories = type === "expense" ? expenseCategories : incomeCategories;

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button size="lg" className="rounded-full h-14 w-14 shadow-lg">
          <Plus className="h-6 w-6" />
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>添加记录</DialogTitle>
        </DialogHeader>
        <form onSubmit={handleSubmit} className="space-y-4">
          <Tabs value={type} onValueChange={(v) => { setType(v as "income" | "expense"); setCategory(""); }}>
            <TabsList className="grid w-full grid-cols-2">
              <TabsTrigger value="expense">支出</TabsTrigger>
              <TabsTrigger value="income">收入</TabsTrigger>
            </TabsList>
            <TabsContent value={type} className="space-y-4 mt-4">
              <div className="space-y-2">
                <Label htmlFor="amount">金额</Label>
                <Input
                  id="amount"
                  type="number"
                  step="0.01"
                  placeholder="0.00"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  required
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="category">分类</Label>
                <Select value={category} onValueChange={setCategory} required>
                  <SelectTrigger>
                    <SelectValue placeholder="选择分类" />
                  </SelectTrigger>
                  <SelectContent>
                    {categories.map((cat) => (
                      <SelectItem key={cat} value={cat}>
                        {cat}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <Label htmlFor="note">备注</Label>
                <Input
                  id="note"
                  placeholder="添加备注（可选）"
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                />
              </div>
            </TabsContent>
          </Tabs>
          <Button type="submit" className="w-full">
            确认添加
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
