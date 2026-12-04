pragma solidity ^0.8.11;
pragma experimental ABIEncoderV2;

contract CompMerchant {
    address private mainContract;

    struct Merchant {
        string  name;
        string  qualification;
        string  password;
        uint  amount;
        uint carbonCredit;
        bytes32[]  myComputerSNs;
        bytes32[]  myGreenCerts;
        mapping(bytes32 => uint) myGreenCertsCount;
    }

    mapping(address => Merchant) public merchantInfo;
    address[] public merchantIndex;
    mapping(address => bool) public isExist;

    constructor() public {
        mainContract = msg.sender;
    }

    modifier onlyMainContract() {
        require(msg.sender == mainContract,"only mainContract can invoke");
        _;
    }

    function payment(uint _amount,bool _payType,address _user) external onlyMainContract {
        require(isExist[_user],"This company is not exist");
        if(_payType) {
            merchantInfo[_user].amount += _amount;
        }else{
            merchantInfo[_user].amount -= _amount;
        }
    }
    
    function add_carbonCredit(uint _carbon,address _user) external onlyMainContract {
        require(isExist[_user],"This company is not exist");
        
        merchantInfo[_user].carbonCredit += _carbon;
    }

    function add_Merchant(string memory _name,string memory _qualification,string memory _password,address _user) external onlyMainContract {
        require(!isExist[_user],"This account exist!");
        merchantInfo[_user].name = _name;
        merchantInfo[_user].qualification = _qualification;
        merchantInfo[_user].password = _password;
        isExist[_user] = true;
        merchantIndex.push(_user);
    }

    function getPassword(address _user) external view onlyMainContract returns(string memory) {
        require(isExist[_user],"This merchant isn't exist");
        return merchantInfo[_user].password;
    }

    function get_CompSNs(address _user) external view onlyMainContract returns(bytes32[] memory) {
        require(isExist[_user],"This account isn't exist");
        return merchantInfo[_user].myComputerSNs;
    }

    function add_CompSN(bytes32 _SN,address _user) external onlyMainContract {
        require(isExist[_user],"This account isn't exist");
        merchantInfo[_user].myComputerSNs.push(_SN);
    }

    function remove_CompSN(bytes32 _SN, address _user) external onlyMainContract {
        require(isExist[_user],"This account isn't exist");
        uint indexToRemove = _findSNIndex(_SN,_user);
        uint lastIndex = merchantInfo[_user].myComputerSNs.length - 1;

        if (indexToRemove != lastIndex) {
            merchantInfo[_user].myComputerSNs[indexToRemove] = merchantInfo[_user].myComputerSNs[lastIndex];
        }
        merchantInfo[_user].myComputerSNs.pop();
    }

    function get_GreenCerts(address _user) external view onlyMainContract returns(bytes32[] memory) {
        require(isExist[_user],"this account isn't exist");
        return merchantInfo[_user].myGreenCerts;
    }

    function add_GreenCert(bytes32 _certId,uint _amount,address _user) external onlyMainContract {
        require(isExist[_user],"This account isn't exist");
        if(merchantInfo[_user].myGreenCertsCount[_certId] == 0) {
            merchantInfo[_user].myGreenCerts.push(_certId);
        }
        merchantInfo[_user].myGreenCertsCount[_certId] += _amount;
    }

    function remove_GreenCert(bytes32 _certId,uint _amount,address _user) external onlyMainContract {
        require(isExist[_user],"This account isn't exist");
        uint indexToRemove = _findCertIndex(_certId,_user);
        uint lastIndex = merchantInfo[_user].myGreenCerts.length - 1;

        if(merchantInfo[_user].myGreenCertsCount[_certId] <= _amount) {
            if (indexToRemove != lastIndex) {
                merchantInfo[_user].myGreenCerts[indexToRemove] = merchantInfo[_user].myGreenCerts[lastIndex];
            }
            merchantInfo[_user].myGreenCerts.pop();
        }else{
            merchantInfo[_user].myGreenCertsCount[_certId] -= _amount;
        }
    }

    function _findSNIndex(bytes32 _SN,address _user) internal view returns (uint) {
        bytes32[] memory SN = merchantInfo[_user].myComputerSNs;
        uint len = SN.length;
        for (uint i = 0; i < len; i++) {
            if (SN[i] == _SN) {
                return i;
            }
        }
        revert("Computer SN not found");
    }

    function _findCertIndex(bytes32 _certId,address _user) internal view returns (uint) {
        bytes32[] memory certs = merchantInfo[_user].myGreenCerts;
        uint len = certs.length;
        for (uint i = 0; i < len; i++) {
            if (certs[i] == _certId) {
                return i;
            }
        }
        revert("Green certificate not found");
    }
}