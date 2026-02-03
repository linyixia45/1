import { useState } from "react";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from "@/app/components/ui/dialog";
import { Button } from "@/app/components/ui/button";
import { Card, CardContent } from "@/app/components/ui/card";
import { Badge } from "@/app/components/ui/badge";
import { Copy, Check, Lightbulb, X } from "lucide-react";
import { toast } from "sonner";

interface Example {
  id: string;
  title: string;
  category: string;
  text: string;
  description: string;
}

const examples: Example[] = [
  {
    id: "1",
    title: "外卖订单",
    category: "餐饮",
    description: "美团、饿了么等外卖平台的订单信息",
    text: `【美团外卖】您已成功下单
商家：麦当劳（朝阳门店）
商品：麦辣鸡腿堡套餐 x1
金额：¥35.50
配送费：¥5.00
实付：¥40.50
订单号：1234567890123`,
  },
  {
    id: "2",
    title: "电商购物",
    category: "购物",
    description: "淘宝、京东、拼多多等电商平台",
    text: `【淘宝】订单支付成功
店铺：Nike官方旗舰店
商品：Air Force 1 运动鞋
尺码：42码
合计：¥799.00
实付：¥749.00（优惠50元）
订单号：TB20240101123456`,
  },
  {
    id: "3",
    title: "出行打车",
    category: "交通",
    description: "滴滴、高德等出行平台",
    text: `【滴滴出行】行程结束
起点：朝阳区国贸
终点：首都机场T3
里程：28.5公里
时长：45分钟
金额：¥128.00
支付方式：微信支付`,
  },
  {
    id: "4",
    title: "工资收入",
    category: "工资",
    description: "银行工资到账短信",
    text: `【招商银行】您账户1234于01月15日15:30
收入人民币15,000.00元
交易类型：工资发放
付款方：ABC科技有限公司
余额：25,360.50元`,
  },
  {
    id: "5",
    title: "电影娱乐",
    category: "娱乐",
    description: "电影票、演出票等",
    text: `【猫眼电影】购票成功
影片：流浪地球3
影院：万达影城（CBD店）
场次：01月20日 19:30
座位：5排6座、5排7座
票价：¥80.00 x 2
服务费：¥6.00
实付：¥166.00`,
  },
  {
    id: "6",
    title: "超市购物",
    category: "购物",
    description: "超市、便利店购物小票",
    text: `【永辉超市】购物小票
商品：牛奶、面包、鸡蛋、水果
数量：12件
会员价优惠：-15.00
总价：¥186.50
实付：¥171.50
支付方式：支付宝`,
  },
  {
    id: "7",
    title: "话费充值",
    category: "通讯",
    description: "手机话费充值",
    text: `【中国移动】充值成功
充值号码：138****8888
充值金额：¥100.00
实际到账：¥100.00
赠送话费：¥5.00
交易时间：2024-01-10 09:30`,
  },
  {
    id: "8",
    title: "房租支出",
    category: "住房",
    description: "房租、物业费等",
    text: `【转账记录】转账成功
收款人：房东张**
金额：¥3,500.00
备注：2024年1月房租
转账时间：2024-01-01 10:00
支付方式：银行转账`,
  },
];

interface SmartImportExamplesProps {
  onSelectExample?: (text: string) => void;
}

export function SmartImportExamples({ onSelectExample }: SmartImportExamplesProps) {
  const [open, setOpen] = useState(false);
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const handleCopy = async (example: Example) => {
    try {
      await navigator.clipboard.writeText(example.text);
      setCopiedId(example.id);
      toast.success("已复制到剪贴板");
      
      setTimeout(() => {
        setCopiedId(null);
      }, 2000);
    } catch {
      toast.error("复制失败");
    }
  };

  const handleUseExample = (example: Example) => {
    if (onSelectExample) {
      onSelectExample(example.text);
      setOpen(false);
      toast.success(`已加载「${example.title}」示例`);
    }
  };

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="ghost" size="sm" className="gap-1 text-muted-foreground">
          <Lightbulb className="h-4 w-4" />
          查看示例
        </Button>
      </DialogTrigger>
      <DialogContent className="max-w-3xl max-h-[85vh] overflow-hidden flex flex-col">
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <Lightbulb className="h-5 w-5 text-yellow-500" />
            智能识别示例
          </DialogTitle>
        </DialogHeader>
        
        <div className="text-sm text-muted-foreground mb-4">
          以下是支持的订单格式示例，点击"使用此示例"可直接体验智能识别功能
        </div>

        <div className="grid gap-3 overflow-y-auto pr-2">
          {examples.map((example) => (
            <Card key={example.id} className="overflow-hidden">
              <CardContent className="p-4">
                <div className="flex items-start justify-between gap-4">
                  <div className="flex-1 space-y-2">
                    <div className="flex items-center gap-2">
                      <h4 className="font-semibold">{example.title}</h4>
                      <Badge variant="secondary">{example.category}</Badge>
                    </div>
                    <p className="text-xs text-muted-foreground">{example.description}</p>
                    <pre className="text-xs bg-muted p-2 rounded-md overflow-x-auto whitespace-pre-wrap font-mono">
                      {example.text}
                    </pre>
                  </div>
                  
                  <div className="flex flex-col gap-2">
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleCopy(example)}
                      className="gap-1"
                    >
                      {copiedId === example.id ? (
                        <>
                          <Check className="h-3 w-3" />
                          已复制
                        </>
                      ) : (
                        <>
                          <Copy className="h-3 w-3" />
                          复制
                        </>
                      )}
                    </Button>
                    
                    {onSelectExample && (
                      <Button
                        size="sm"
                        onClick={() => handleUseExample(example)}
                      >
                        使用此示例
                      </Button>
                    )}
                  </div>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      </DialogContent>
    </Dialog>
  );
}

export { examples };
