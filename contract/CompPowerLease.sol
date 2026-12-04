pragma solidity ^0.8.11;
pragma experimental ABIEncoderV2;

import "./CompMachine.sol";
import "./GreenCert.sol";
import "./User.sol";
import "./CompMerchant.sol";
import "./PowerCompany.sol";

contract CompPowerLease {
    CompMachine private machines;
    GreenCert private greenCerts;
    CompMerchant private computingMerchants;
    User private userAccounts;
    PowerCompany private powerCompanys;
    address private owner;

    // 查询设备信息返回结构体
    struct compInfo {
        address owner;  
        uint8 greenLevel;
        uint8 status;
        bytes32 lastUpdateHash;
        uint256 lastUpdateTime;
    }

    // 辅助函数：将 string 转换为 bytes32（长度不超过32字节）
    function stringToBytes32(string memory source) internal pure returns (bytes32 result) {
        bytes memory temp = bytes(source);
        if (temp.length == 0) {
            return 0x0;
        }
        assembly {
            result := mload(add(source, 32))
        }
    }
    
    

    //构造函数，将合约创建者设为拥有者
    constructor() public {
        machines =new CompMachine();
        greenCerts = new GreenCert();
        computingMerchants = new CompMerchant();
        userAccounts = new User();
        powerCompanys = new PowerCompany();
        
        owner = msg.sender;
    }

    // 修饰器：仅商家可用
    modifier onlyMerchant() {
        require(computingMerchants.isExist(msg.sender), "only merchant can invoke this method!");
        _;
    }

    // 修饰器：仅用户可用
    modifier onlyUser(bytes32 _userId) {
        require(userAccounts.isExist(_userId), "only user can invoke this method!");
        _;
    }

    // 修饰器：仅电力公司可用
    modifier onlyPowerCompany() {
        require(powerCompanys.isExist(msg.sender), "only powercompany can invoke this method!");
        _;
    }

    // 注册（用户/商家/电力公司）
    function register(
    string memory _name,
    string memory _qualification,  // 用户=身份证，商家/电力=资质
    string memory _password,
    uint _accountType
    ) public {
        if (_accountType == 1) {
            // 用户注册：_qualification 作为身份证号
            require(bytes(_qualification).length == 18, "ID card must be 18 characters");
            
            bytes18 cardId = bytes18(stringToBytes32(_qualification));
            userAccounts.addAccount(_name, cardId, _password);
        } else if (_accountType == 2) {
            // 商家注册：_qualification 作为资质证明
            require(bytes(_qualification).length > 0, "Qualification required");
            
            computingMerchants.add_Merchant(_name, _qualification, _password, msg.sender);
        } else {
            // 电力公司注册
            require(bytes(_qualification).length > 0, "Qualification required");
            
            powerCompanys.addPowerCompany(_name, _qualification, _password, msg.sender);
        }
    }

    // 获取密码（通过账户地址和类型）
    function get_password(address user,string memory _user,uint _accountType) public view returns (string memory) {
        if (_accountType == 1) {
            return userAccounts.getPassword(stringToBytes32(_user));
        } else if (_accountType == 2) {
            return computingMerchants.getPassword(user);
        } else {
            return powerCompanys.getPassword(user);
        }
    }
    
     // 获取绿证详细信息 
    function get_certInfo(string memory _certId)
        public
        view
        returns (
            bytes32,
            string memory,
            string memory,
            uint256,
            uint256,
            address,
            string memory
        )
    {
        bytes32 certIdBytes = stringToBytes32(_certId);
        return greenCerts.getCertInfo(certIdBytes);
    }

     // 内部函数：根据 SN 获取设备信息（参数为 string，内部转换）
    function get_machineInfo(string memory _SN) internal view returns (address, uint8, uint8, bytes32, uint256) {
        bytes32 snBytes = stringToBytes32(_SN);
        return machines.getMachineInfo(snBytes);
    }

    // 发放绿证（电力公司调用）
    function add_certInfo(
        string memory _certId,
        string memory _powerType,
        string memory _plantLocation,
        uint256 _generateStartTime,
        uint256 _generateEndTime,
        uint256 _generateAmount,
        string memory _issuingAuthority
    ) public onlyPowerCompany {
        bytes32 certIdBytes = stringToBytes32(_certId);
        greenCerts.addGreenCert(
            certIdBytes,
            _powerType,
            _plantLocation,
            _generateStartTime,
            _generateEndTime,
            _generateAmount,
            msg.sender,
            _issuingAuthority
        );
        powerCompanys.add_greenCertId(certIdBytes, msg.sender);
    }
    
    //商家获取绿证市场
    function get_greenCertList() external view returns(certInfo[] memory) {
        return greenCerts.get_greenCertsList();
    }
    
    // 添加设备（商家调用） 
    function add_compInfo(string memory _SN, string memory _CPU, string memory _GPU) public onlyMerchant {
        bytes32 snBytes = stringToBytes32(_SN);
        machines.addComputer(snBytes, _CPU, _GPU, msg.sender);
        computingMerchants.add_CompSN(snBytes, msg.sender);
    }
    
    // 商家查询自己的设备信息
    function get_machineInfo_forMerchant(address _user) public view onlyMerchant returns (compInfo[] memory) {
        bytes32[] memory comp = computingMerchants.get_CompSNs(_user);
        uint len = comp.length;
        compInfo[] memory res = new compInfo[](len);
        for (uint i = 0; i < len; i++) {
            (address owner, uint8 greenlevel, uint8 status, bytes32 lastHash, uint256 lastTime) = machines.getMachineInfo(comp[i]);
            res[i] = compInfo(owner, greenlevel, status, lastHash, lastTime);
        }
        return res;
    }
    
    //商家给设备绑定绿证
    function bind_greenCert(string memory _SN,string memory _certId,uint _count) public onlyMerchant {
        machines.addGreenCert(stringToBytes32(_SN),_certId,_count,100);
    }

    // 获取商家持有的绿证列表（返回 bytes32 数组）
    function get_certs(address _user) public view onlyMerchant returns (bytes32[] memory) {
        return computingMerchants.get_GreenCerts(_user);
    }

    // 绿证交易（商家购买） 
    function transact_greenCert(string memory _certId, uint _amount) public onlyMerchant returns (uint) {
        bytes32 certIdBytes = stringToBytes32(_certId);
        greenCerts.deleteCertCount(certIdBytes, _amount);
        computingMerchants.add_GreenCert(certIdBytes, _amount, msg.sender);
        return 1;
    }
    
    // 用户查询设备信息（批量）
    function get_machineInfo_forUser(string[] memory _compSNs)
        public view
        returns (compInfo[] memory)
    {
        uint len = _compSNs.length;
        require(len > 0, "This SN array is null");
        compInfo[] memory res = new compInfo[](len);
        for (uint i = 0; i < len; i++) {
            (address owner, uint8 greenlevel, uint8 status, bytes32 lastHash, uint256 lastTime) = get_machineInfo(_compSNs[i]);
            res[i] = compInfo(owner, greenlevel, status, lastHash, lastTime);
        }
        return res;
    }

    // 租赁设备
    function lease_machine(string memory _SN, uint _leaseTime, uint _amount,bytes32 _user) public onlyUser(_user)
     returns(uint) {
        bytes32 snBytes = stringToBytes32(_SN);
        machines.setMachineStatus(snBytes, 2);
        
        userAccounts.addOrder(snBytes,_leaseTime,_amount,_user);
        (address owner, , , , ) = machines.getMachineInfo(snBytes);
        computingMerchants.payment(_amount, true, owner);
        return 1;
    }
    
    // 获取设备绑定的绿证信息（通过设备SN）
    function get_greenCertsBySN(string memory _SN) 
        public 
        view 
        returns (string[] memory, uint256[] memory) 
    {
        bytes32 snBytes = stringToBytes32(_SN);
        return machines.getGreenCertInfo(snBytes);
    }

    // 续租
    function lease_renew(string memory _SN, uint _leaseTime, uint _amount,bytes32 _user) public onlyUser(_user) returns (uint) {
        userAccounts.updateOrder(stringToBytes32(_SN),_leaseTime,_amount,_user);
        return 1;
    }

    // 归还设备
    function giveback_Machine(string memory _SN,string memory _user,uint _carbonCredit) public onlyUser(stringToBytes32(_user)) returns (uint){
        bytes32 snBytes = stringToBytes32(_SN);
        machines.setMachineStatus(snBytes, 1);
        userAccounts.finishOrder(snBytes,stringToBytes32(_user),_carbonCredit * 40/100);
        
        (address owner, , , , ) = machines.getMachineInfo(snBytes);
        computingMerchants.add_carbonCredit(_carbonCredit * 60/100,owner);
        return 1;
    }
}
