pragma solidity ^0.8.11;
pragma experimental ABIEncoderV2;

struct certInfo {
    bytes32 certId;
    string powerType;
    string plantLocation;
    uint generateStartTime;
    uint generateEndTime;
    uint count;
    string issuingAuthority;
}

contract GreenCert {
    address private mainContract;

    struct CertBasic {
        bytes32 certId;
        bytes32 onChainHash;
        string powerType;
        string plantLocation;
        uint256 generateStartTime;
        uint256 generateEndTime;
    }

    struct CertEnergy {
        uint256 generateAmount;
        uint256 certCount;
    }

    struct CertIssuer {
        address issuerName;
        string issuingAuthority;
    }

    mapping(bytes32 => CertBasic) public certBasic;
    mapping(bytes32 => CertEnergy) public certEnergy;
    mapping(bytes32 => CertIssuer) public certIssuer;
    mapping(bytes32 => bool) public certExists;
    bytes32[] public greenCertsIndex;

    constructor() public {
        mainContract = msg.sender;
    }

    modifier onlyMainContract() {
        require(msg.sender == mainContract, "only mainContract can invoke!");
        _;
    }

    function addGreenCert(
        bytes32 _certId,
        string memory _powerType,
        string memory _plantLocation,
        uint256 _generateStartTime,
        uint256 _generateEndTime,
        uint256 _generateAmount,
        address _issuerAddress,
        string memory _issuingAuthority
    ) external onlyMainContract {
        require(!certExists[_certId], "Cert exists!");
        
        certBasic[_certId] = CertBasic({
            certId: _certId,
            onChainHash: keccak256(abi.encodePacked(_plantLocation, _generateStartTime, _generateEndTime)),
            powerType: _powerType,
            plantLocation: _plantLocation,
            generateStartTime: _generateStartTime,
            generateEndTime: _generateEndTime
        });

        certEnergy[_certId] = CertEnergy({
            generateAmount: _generateAmount,
            certCount: _generateAmount / 1000
        });

        certIssuer[_certId] = CertIssuer({
            issuerName: _issuerAddress,
            issuingAuthority: _issuingAuthority
        });

        certExists[_certId] = true;
        greenCertsIndex.push(_certId);
    }

    function removeGreenCert(bytes32 _certId,uint _amount) external onlyMainContract {
        require(certExists[_certId],"cert not exist!");
        certEnergy[_certId].certCount -= _amount;
    }
    
    function get_greenCertsList() external view onlyMainContract returns(certInfo[] memory){
        uint len = greenCertsIndex.length;
        
        certInfo[] memory certs = new certInfo[](len);
        
        for(uint i = 0;i<len;i++) {
            certInfo memory cert;
            
            cert.certId = certBasic[greenCertsIndex[i]].certId;
            cert.powerType = certBasic[greenCertsIndex[i]].powerType;
            cert.plantLocation = certBasic[greenCertsIndex[i]].plantLocation;
            cert.generateStartTime = certBasic[greenCertsIndex[i]].generateStartTime;
            cert.generateEndTime = certBasic[greenCertsIndex[i]].generateEndTime;
            cert.count = certEnergy[greenCertsIndex[i]].certCount;
            cert.issuingAuthority = certIssuer[greenCertsIndex[i]].issuingAuthority;
            
            certs[i] = cert;
        }
        
        return certs;
    }

    function getCertInfo(bytes32 _certId) external view onlyMainContract returns(bytes32,string memory,string memory,uint256,uint256,address,string memory) {
        return (
            certBasic[_certId].onChainHash,
            certBasic[_certId].powerType,
            certBasic[_certId].plantLocation,
            certBasic[_certId].generateStartTime,
            certBasic[_certId].generateEndTime,
            certIssuer[_certId].issuerName,
            certIssuer[_certId].issuingAuthority
        );
    }

    function deleteCertCount(bytes32 _certId,uint _amount) external onlyMainContract {
        require(certExists[_certId],"cert not exist!");
        require(certEnergy[_certId].certCount >= _amount,"Insufficient balance");
        certEnergy[_certId].certCount -= _amount;
    }
}