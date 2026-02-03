import { Button } from "@/app/components/ui/button";
import { Upload } from "lucide-react";
import { useRef } from "react";
import { toast } from "sonner";

interface Transaction {
  id: string;
  type: "income" | "expense";
  amount: number;
  category: string;
  date: string;
  note: string;
}

interface ImportButtonProps {
  onImport: (transactions: Transaction[]) => void;
}

export function ImportButton({ onImport }: ImportButtonProps) {
  const fileInputRef = useRef<HTMLInputElement>(null);

  const handleImport = (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = (e) => {
      try {
        const content = e.target?.result as string;
        const data = JSON.parse(content);
        
        // Validate data structure
        if (Array.isArray(data)) {
          const validTransactions = data.filter(t => 
            t.id && t.type && t.amount !== undefined && t.category && t.date
          );
          
          if (validTransactions.length > 0) {
            onImport(validTransactions);
            toast.success(`成功导入 ${validTransactions.length} 条记录`);
          } else {
            toast.error("文件格式不正确");
          }
        } else {
          toast.error("文件格式不正确");
        }
      } catch (error) {
        toast.error("文件解析失败，请确保是有效的JSON文件");
      }
    };
    
    reader.readAsText(file);
    
    // Reset input
    if (fileInputRef.current) {
      fileInputRef.current.value = "";
    }
  };

  return (
    <>
      <Button 
        variant="outline" 
        size="sm"
        onClick={() => fileInputRef.current?.click()}
      >
        <Upload className="h-4 w-4 mr-2" />
        导入数据
      </Button>
      <input
        ref={fileInputRef}
        type="file"
        accept=".json"
        onChange={handleImport}
        className="hidden"
      />
    </>
  );
}
