pragma solidity ^0.8.11;
pragma experimental ABIEncoderV2;

//设备更新信息
    struct Computer {
        bytes32 SN;             //设备SN
        address owner;          //设备拥有者
        uint8 greenLevel;       //绿色等级
        uint8 status;           //状态(1=在线,2=租赁中,3=维修中)
        bytes32 lastUpdateHash; //上次更新哈希
        uint256 lastUpdateTime; //上次更新时间
    }
    
    //设备配置信息
    struct Performance {
        uint FLOPS;              //算力指标(单位:十亿次/秒)
        uint Efficiency;         //能效比(单位:TOP/s)
        uint Delay;              //网络延迟
        uint Power;              //功率水平
    }

    //证书记录
    struct certRecord {
        bytes32 bindSN;          //绑定的设备SN
        uint offsetPower;         //可抵消电力总量
        string[] certId;         //证书id
        uint[] purchaseTime;     //添加时间
    }

contract CompMachine {
    address private mainContract;

    mapping(bytes32 => Computer) public computer;
    bytes32[] public computerSNIndex;
    mapping(bytes32 => certRecord) public greenCerts;
    mapping(bytes32 => Performance) public computerPerformance;

    constructor() public {
        mainContract = msg.sender;
    }

    // 统一权限修饰符
    modifier onlyMainContract() {
        require(msg.sender == mainContract,"Only mainContract can invoke!");
        _;
    }

    // 工具函数：先定义！！！（放在所有调用它的函数前面）
    function updateGreenLevel(bytes32 _SN) internal onlyMainContract {
        uint certPower = greenCerts[_SN].offsetPower;
        
        if (certPower >= 1000) {
            computer[_SN].greenLevel = 1;
        } else if (certPower >= 500) {
            computer[_SN].greenLevel = 2;
        }
    }

    // 内部工具函数
    function _findcomputerIndex(bytes32 _SN) internal view returns(uint) {
        uint len = computerSNIndex.length;
        for(uint i = 0; i < len; i++) {
            if(computerSNIndex[i] == _SN) {
                return i;
            }
        }
        revert("Computer SN not found");
    }

    // 新建设备
    function addComputer(bytes32 _SN,string memory _CPU,string memory _GPU,address _owner) external onlyMainContract {
        require(computer[_SN].owner == address(0),"This SN has already exist!");
        
        computer[_SN].SN = _SN;
        computer[_SN].owner = _owner;
        computer[_SN].greenLevel = 0;
        computer[_SN].status = 3;
        computer[_SN].lastUpdateHash = keccak256(abi.encode(_CPU,_GPU,block.timestamp));
        computer[_SN].lastUpdateTime = block.timestamp;
        
        computerSNIndex.push(_SN);
    }
    
    //更新设备性能(零知识量证明)
    function updatePerformance(bytes32 _SN,uint _FLOPS,uint _Efficiency,uint _Delay,uint _Power) external onlyMainContract{
        require(computer[_SN].owner != address(0),"This SN is empty!");
        
        computerPerformance[_SN].FLOPS = _FLOPS;
        computerPerformance[_SN].Efficiency = _Efficiency;
        computerPerformance[_SN].Delay = _Delay;
        computerPerformance[_SN].Power = _Power;
    }

    // 删除设备
    function deleteComputer(bytes32 _SN) external onlyMainContract {
        require(computer[_SN].owner != address(0),"This SN is empty!");
        uint indexToRemove = _findcomputerIndex(_SN);
        uint lastIndex = computerSNIndex.length - 1;

        if (indexToRemove != lastIndex) {
            computerSNIndex[indexToRemove] = computerSNIndex[lastIndex];
        }
        computerSNIndex.pop();
        delete computer[_SN];
        delete computerPerformance[_SN];
    }

    // 修改设备状态
    function setMachineStatus(bytes32 _SN, uint8 _status) external onlyMainContract {
        computer[_SN].status = _status;
    }
    
    //条件查询
    function filterMachineSNs(
        uint256 minFLOPS,
        uint256 minEfficiency,
        uint256 maxDelay,
        uint256 maxPower
    ) public view returns (bytes32[] memory) {
    
    uint len = computerSNIndex.length;
    bytes32[] memory temp = new bytes32[](len);
    uint256 count = 0;
    
    for (uint256 i = 0;i < len;i++) {
        Performance memory performance = computerPerformance[computerSNIndex[i]];
        if (performance.FLOPS >= minFLOPS &&
            performance.Efficiency >= minEfficiency &&
            performance.Delay <= maxDelay &&
            performance.Power <= maxPower) {
            
            temp[count] = computerSNIndex[i];
            count++;
        }
    }
    
    // 一行搞定压缩（使用内联汇编或简单循环）
    bytes32[] memory result = new bytes32[](count);
    for (uint256 i = 0; i < count; i++) {
        result[i] = temp[i];
    }
    
    return result;
}

    
    // 查询单个设备信息
    function getMachineInfo(bytes32 _SN) external view onlyMainContract returns(address,uint8,uint8,bytes32,uint256) {
        require(computer[_SN].owner != address(0),"This SN is empty!");
        Computer memory comp = computer[_SN];
        return (comp.owner, comp.greenLevel, comp.status, comp.lastUpdateHash, comp.lastUpdateTime);
    }

    // 查询设备绑定绿证
    function getGreenCertInfo(bytes32 _SN) external view onlyMainContract returns(string[] memory,uint256[] memory) {
        certRecord memory cert = greenCerts[_SN];
        return (cert.certId,cert.purchaseTime);
    }

    // 绑定绿证（调用上方已定义的 updateGreenLevel)
    function addGreenCert(bytes32 _SN,string memory _certId,uint _count,uint _power) external onlyMainContract {
        require(_count > 0, "Count must be greater than 0");
        certRecord storage certInfo = greenCerts[_SN];
        
        uint len = certInfo.certId.length;
        bool flag = false;
        for(uint i=0;i<len;i++) {
            if(keccak256(bytes(certInfo.certId[i])) == keccak256(bytes(_certId))) {
                flag = true;
                certInfo.offsetPower += _count*_power;
            }
        }
        
        if(!flag) {
            certInfo.certId.push(_certId);
            certInfo.offsetPower += _power*_count;
            certInfo.purchaseTime.push(block.timestamp);
        }
        
        updateGreenLevel(_SN);
    }

    // 移除绿证
    function removeGreenCert(bytes32 _SN,uint _usedPower) external onlyMainContract {
        certRecord storage cert = greenCerts[_SN];
        if(_usedPower < cert.offsetPower) {
            cert.offsetPower -= _usedPower;
        }else{
            delete greenCerts[_SN];
        }
    } 

    // 更新设备配置哈希
    function updateMachineInfo(bytes32 _SN,string memory _CPU,string memory _GPU) external onlyMainContract returns(bytes32) {
        bytes32 newHash = keccak256(abi.encode(_CPU,_GPU,block.timestamp));
        computer[_SN].lastUpdateHash = newHash;
        computer[_SN].lastUpdateTime = block.timestamp;
        return newHash;
    }
}