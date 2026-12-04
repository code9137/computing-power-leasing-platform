pragma solidity ^0.8.11;
pragma experimental ABIEncoderV2;

contract PowerCompany {
    address private mainContract;

    struct PowerCompany {
        string name;
        string  qualification;
        string  password;
        uint  amount;
        address  owner;
        bytes32[] publishedCerts;
    }

    mapping(address => PowerCompany) public powerCompanys;
    address[] public powerCompanysINdex;
    mapping(address => bool) public isExist;

    constructor() public {
        mainContract = msg.sender;
    }

    modifier onlyMainContract() {
        require(msg.sender == mainContract,"only mainContract can invoke");
        _;
    }

    function addPowerCompany(string memory _name,string memory _qualification,string memory _password,address _user) external onlyMainContract {
        require(!isExist[_user],"This company exist");
        powerCompanys[_user].name = _name;
        powerCompanys[_user].qualification = _qualification;
        powerCompanys[_user].password = _password;
        powerCompanys[_user].owner = _user;
        isExist[_user] = true;
        powerCompanysINdex.push(_user);
    }

    function getPassword(address _user) external view onlyMainContract returns(string memory) {
        require(isExist[_user],"This powercompany isn't exist");
        return powerCompanys[_user].password;
    }

    function add_greenCertId(bytes32 _certId,address _user) external onlyMainContract {
        require(isExist[_user],"This powercompany isn't exist");
        powerCompanys[_user].publishedCerts.push(_certId);
    }
}