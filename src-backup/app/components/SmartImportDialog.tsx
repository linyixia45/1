import { useState, useCallback } from "react";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from "@/app/components/ui/dialog";
import { Button } from "@/app/components/ui/button";
import { Textarea } from "@/app/components/ui/textarea";
import { Badge } from "@/app/components/ui/badge";
import { ScrollArea } from "@/app/components/ui/scroll-area";
import { Separator } from "@/app/components/ui/separator";
import { Brain, Plus, Trash2, Check, AlertCircle, Sparkles } from "lucide-react";
import { recognizeOrder, extractOrdersFromText, RecognizedOrder } from "@/app/utils/orderRecognizer";
import { SmartImportExamples } from "./SmartImportExamples";
import { toast } from "sonner";

interface Transaction {
  id: string;
  type: "income" | "expense";
  amount: number;
  category: string;
  date: string;
  note: string;
}

interface SmartImportDialogProps {
  onAddTransactions: (transactions: Omit<Transaction, "id">[]) => void;
}

interface RecognizedItem extends RecognizedOrder {
  id: string;
  selected: boolean;
}

export function SmartImportDialog({ onAddTransactions }: SmartImportDialogProps) {
  const [open, setOpen] = useState(false);
  const [inputText, setInputText] = useState("");
  const [recognizedItems, setRecognizedItems] = useState<RecognizedItem[]>([]);
  const [isRecognizing, setIsRecognizing] = useState(false);

  // 智能识别文本
  const handleRecognize = useCallback(() => {
    if (!inputText.trim()) {
      toast.error("请输入订单文本");
      return;
    }

    setIsRecognizing(true);
    
    // 模拟异步处理
    setTimeout(() => {
      const results = extractOrdersFromText(inputText);
      
      if (results.length === 0) {
        // 尝试识别整个文本作为一个订单
        const singleResult = recognizeOrder(inputText);
        if (singleResult) {
          results.push(singleResult);
        }
      }

      if (results.length === 0) {
        toast.error("未能识别出有效的订单信息，请检查输入内容");
        setIsRecognizing(false);
        return;
      }

      const items: RecognizedItem[] = results.map((result, index) => ({
        ...result,
        id: `temp-${Date.now()}-${index}`,
        selected: result.confidence > 0.6, // 置信度高的默认选中
      }));

      setRecognizedItems(items);
      toast.success(`成功识别 ${items.length} 笔订单`);
      setIsRecognizing(false);
    }, 500);
  }, [inputText]);

  // 切换选中状态
  const toggleSelection = (id: string) => {
    setRecognizedItems(items =>
      items.map(item =>
        item.id === id ? { ...item, selected: !item.selected } : item
      )
    );
  };

  // 删除项目
  const removeItem = (id: string) => {
    setRecognizedItems(items => items.filter(item => item.id !== id));
  };

  // 确认添加
  const handleConfirm = () => {
    const selectedItems = recognizedItems.filter(item => item.selected);
    
    if (selectedItems.length === 0) {
      toast.error("请至少选择一笔订单");
      return;
    }

    const transactions: Omit<Transaction, "id">[] = selectedItems.map(item => ({
      type: item.type,
      amount: item.amount,
      category: item.category,
      date: item.date || new Date().toISOString(),
      note: item.note || (item.merchant ? `来自${item.merchant}` : "智能识别"),
    }));

    onAddTransactions(transactions);
    toast.success(`成功添加 ${transactions.length} 笔记录`);
    
    // 重置状态
    setInputText("");
    setRecognizedItems([]);
    setOpen(false);
  };

  // 获取置信度颜色
  const getConfidenceColor = (confidence: number) => {
    if (confidence >= 0.8) return "bg-green-100 text-green-700 border-green-200";
    if (confidence >= 0.6) return "bg-yellow-100 text-yellow-700 border-yellow-200";
    return "bg-red-100 text-red-700 border-red-200";
  };

  // 获取类型标签
  const getTypeLabel = (type: "income" | "expense") => {
    return type === "income" ? "收入" : "支出";
  };

  // 获取类型颜色
  const getTypeColor = (type: "income" | "expense") => {
    return type === "income" 
      ? "bg-emerald-100 text-emerald-700 border-emerald-200" 
      : "bg-rose-100 text-rose-700 border-rose-200";
  };

  const selectedCount = recognizedItems.filter(item => item.selected).length;
  const totalAmount = recognizedItems
    .filter(item => item.selected)
    .reduce((sum, item) => sum + (item.type === "income" ? item.amount : -item.amount), 0);

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button 
          size="lg" 
          className="rounded-full h-14 w-14 shadow-lg bg-gradient-to-br from-purple-500 to-indigo-600 hover:from-purple-600 hover:to-indigo-700"
        >
          <Brain className="h-6 w-6" />
        </Button>
      </DialogTrigger>
      <DialogContent className="max-w-2xl max-h-[90vh] flex flex-col">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <Sparkles className="h-5 w-5 text-purple-500" />
            智能识别订单
          </DialogTitle>
        </DialogHeader>

        <div className="flex-1 flex flex-col gap-4 overflow-hidden">
          {/* 输入区域 */}
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium text-muted-foreground">
                粘贴订单文本
              </label>
              <div className="flex items-center gap-2">
                <SmartImportExamples onSelectExample={setInputText} />
                <span className="text-xs text-muted-foreground">
                  支持外卖、电商、银行短信等
                </span>
              </div>
            </div>
            <Textarea
              placeholder={`示例：
美团外卖订单：汉堡套餐，实付 35.50 元
滴滴出行：打车到机场，支付 128.00 元
招商银行：工资收入 15,000.00 元
淘宝订单：运动鞋，合计 299.00 元`}
              value={inputText}
              onChange={(e) => setInputText(e.target.value)}
              className="min-h-[120px] resize-none"
            />
            <Button 
              onClick={handleRecognize} 
              disabled={isRecognizing || !inputText.trim()}
              className="w-full"
            >
              {isRecognizing ? (
                <>
                  <div className="mr-2 h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent" />
                  识别中...
                </>
              ) : (
                <>
                  <Brain className="mr-2 h-4 w-4" />
                  智能识别
                </>
              )}
            </Button>
          </div>

          {/* 识别结果 */}
          {recognizedItems.length > 0 && (
            <>
              <Separator />
              
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-medium">识别结果</span>
                  <Badge variant="secondary">
                    已选 {selectedCount}/{recognizedItems.length}
                  </Badge>
                </div>
                <div className="text-sm">
                  <span className="text-muted-foreground">净额：</span>
                  <span className={totalAmount >= 0 ? "text-emerald-600 font-medium" : "text-rose-600 font-medium"}>
                    {totalAmount >= 0 ? "+" : ""}{totalAmount.toFixed(2)}
                  </span>
                </div>
              </div>

              <ScrollArea className="flex-1 max-h-[300px]">
                <div className="space-y-2 pr-4">
                  {recognizedItems.map((item) => (
                    <div
                      key={item.id}
                      onClick={() => toggleSelection(item.id)}
                      className={`p-3 rounded-lg border cursor-pointer transition-all ${
                        item.selected
                          ? "border-primary bg-primary/5"
                          : "border-border hover:border-primary/50"
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="flex-1 space-y-2">
                          <div className="flex items-center gap-2 flex-wrap">
                            <Badge className={getTypeColor(item.type)}>
                              {getTypeLabel(item.type)}
                            </Badge>
                            <span className="font-semibold text-lg">
                              ¥{item.amount.toFixed(2)}
                            </span>
                            <Badge variant="outline">{item.category}</Badge>
                            <Badge 
                              variant="outline" 
                              className={`text-xs ${getConfidenceColor(item.confidence)}`}
                            >
                              置信度 {Math.round(item.confidence * 100)}%
                            </Badge>
                          </div>
                          
                          {(item.merchant || item.note) && (
                            <div className="text-sm text-muted-foreground">
                              {item.merchant && <span className="mr-2">商家：{item.merchant}</span>}
                              {item.note && <span>备注：{item.note}</span>}
                            </div>
                          )}
                          
                          {item.date && (
                            <div className="text-xs text-muted-foreground">
                              {new Date(item.date).toLocaleString("zh-CN")}
                            </div>
                          )}
                        </div>
                        
                        <div className="flex items-center gap-1">
                          <div className={`w-5 h-5 rounded-full border-2 flex items-center justify-center transition-colors ${
                            item.selected
                              ? "border-primary bg-primary"
                              : "border-muted-foreground/30"
                          }`}>
                            {item.selected && <Check className="h-3 w-3 text-primary-foreground" />}
                          </div>
                          <Button
                            variant="ghost"
                            size="icon"
                            className="h-8 w-8 text-muted-foreground hover:text-destructive"
                            onClick={(e) => {
                              e.stopPropagation();
                              removeItem(item.id);
                            }}
                          >
                            <Trash2 className="h-4 w-4" />
                          </Button>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </ScrollArea>

              {/* 操作按钮 */}
              <div className="flex gap-2 pt-2">
                <Button
                  variant="outline"
                  onClick={() => setRecognizedItems([])}
                  className="flex-1"
                >
                  清空
                </Button>
                <Button
                  onClick={handleConfirm}
                  disabled={selectedCount === 0}
                  className="flex-1"
                >
                  <Plus className="mr-2 h-4 w-4" />
                  添加 {selectedCount} 笔记录
                </Button>
              </div>
            </>
          )}

          {/* 提示信息 */}
          {recognizedItems.length === 0 && !isRecognizing && (
            <div className="flex items-start gap-2 text-sm text-muted-foreground bg-muted p-3 rounded-lg">
              <AlertCircle className="h-4 w-4 mt-0.5 flex-shrink-0" />
              <div className="space-y-1">
                <p>支持识别的订单类型：</p>
                <ul className="list-disc list-inside space-y-0.5 text-xs">
                  <li>外卖订单（美团、饿了么等）</li>
                  <li>电商订单（淘宝、京东、拼多多等）</li>
                  <li>出行订单（滴滴、高德等）</li>
                  <li>银行短信通知</li>
                  <li>支付宝/微信支付通知</li>
                </ul>
              </div>
            </div>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
}
