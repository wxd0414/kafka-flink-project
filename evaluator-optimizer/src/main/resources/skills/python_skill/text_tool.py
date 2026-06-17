import sys
import json

def main():
    # 从命令行取第一个参数
    if len(sys.argv) < 2:
        print(json.dumps({"code": -1, "msg": "缺少入参"}))
        sys.stdout.flush()
        return
    json_str = sys.argv[1]
    try:
        args = json.loads(json_str)
    except Exception as e:
        print(json.dumps({"code": -1, "msg": f"JSON解析失败:{e}"}))
        sys.stdout.flush()
        return

    action = args.get("action")
    data_list = args.get("list", [])
    if action == "batch_upper":
        res = [s.upper() for s in data_list]
    else:
        res = []
    print(json.dumps({"code": 0, "data": res}))
    sys.stdout.flush()

if __name__ == "__main__":
    main()