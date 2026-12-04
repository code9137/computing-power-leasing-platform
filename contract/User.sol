pragma solidity ^0.8.11;
pragma experimental ABIEncoderV2;

contract User {
    address private mainContract;

    struct User {
        string  name;           //用户名称
        bytes18  cardId;        //身份证
        string  password;       //密码
        uint amount;            //账户金额
        uint carbonCredit;       //碳积分
        string[]  myNFT;        //算力NFT列表
    }
    
     //用户订单详情和状态
    struct orderInfo {
        bytes32 compSN;         //租赁设备SN
        uint256 startTime;      //开始时间
        uint256 endTime;        //结束时间
        uint orderAmount;
        bool compStatus;        //设备状态
        uint orderStatus;       //订单状态(0=未付费)
    }

    mapping(bytes32 => User) public userAccounts;        //用户基础信息列表
    mapping(bytes32 => orderInfo[]) public userOrders;   //用户订单信息列表
    bytes32[] public accountsIndex;                      //用户编号索引
    mapping(bytes32 => bool) public isExist;             //用户是否存在

    constructor() public {
        mainContract = msg.sender;
    }

    //修饰器，仅主合约可调用
    modifier onlyMainContract() {
        require(msg.sender == mainContract,"only mainContract can invoke");
        _;
    }

    //添加账户(注册)
    function addAccount(string memory _name,bytes18 _cardId,string memory _password) external onlyMainContract {
        bytes32 cardHash = keccak256(abi.encode(_cardId));
        require(!isExist[cardHash],"This account exist");
        
        userAccounts[cardHash].name = _name;
        userAccounts[cardHash].cardId = _cardId;
        userAccounts[cardHash].password = _password;
        userAccounts[cardHash].carbonCredit = 0;
        isExist[cardHash] = true;
        accountsIndex.push(cardHash);
    }

    //获取密码
    function getPassword(bytes32 _user) external view onlyMainContract returns(string memory) {
        require(isExist[_user],"This user isn't exist");
        return userAccounts[_user].password;
    }
    
    //账户金额充值
    function raiseMoney(bytes32 _user,uint _amount) external onlyMainContract {
        require(isExist[_user],"This user isn't exist");
        
        userAccounts[_user].amount += _amount;
    }
    
    //获取用户订单列表
    function get_userOrders(bytes32 _user) external view onlyMainContract returns(orderInfo[] memory) {
        require(isExist[_user],"This user isn't exist");
        
        return userOrders[_user];
    }

    //添加订单信息(租赁)
    function addOrder(bytes32 _SN,uint256 _leaseTime,uint _amount,bytes32 _user) external onlyMainContract {
        require(isExist[_user],"This user isn't exist");
        
        orderInfo memory order;
        
        if(_amount > 0) {
            require(userAccounts[_user].amount >= _amount, "Insufficient balance");
            
            userAccounts[_user].amount -= _amount;
            order.orderStatus = 1;
        }
        order.compSN = _SN;
        order.startTime = block.timestamp;
        order.endTime = block.timestamp + _leaseTime;
        order.orderAmount = _amount;
        
        userOrders[_user].push(order);
    }
    
    function updateOrder(bytes32 _SN,uint256 _leaseTime,uint _amount,bytes32 _user) external onlyMainContract {
        uint len = userOrders[_user].length;
        
        for(uint i = 0;i < len;i++) {
            if(userOrders[_user][i].compSN == _SN) {
                if(_amount > 0) {
                    require(userAccounts[_user].amount >= _amount, "Insufficient balance");
                    
                    userAccounts[_user].amount -= _amount;
                    userOrders[_user][i].orderStatus = 1;
                }else{
                    userOrders[_user][i].orderStatus = 0;
                }
                break;
            }
        }
    }

    //完成订单(结算)
    function finishOrder(bytes32 _SN,bytes32 _user,uint _carbon) external onlyMainContract {
        uint len = userOrders[_user].length;
        
        for(uint i = 0;i < len;i++) {
            if(userOrders[_user][i].compSN == _SN) {
                require(userOrders[_user][i].orderStatus == 1,"You haven't pay for this machine");
                
                userOrders[_user][i].orderStatus = 2;
                break;
            }
        }
        
        userAccounts[_user].carbonCredit += _carbon;
    }
}