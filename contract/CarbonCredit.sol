// SPDX-License-Identifier: UNLICENSED
pragma solidity ^0.6.10;
pragma experimental ABIEncoderV2;

struct  good{
    string id;
    string name;
    uint price;
    uint count;
    bool effectivity;
}

contract CarbonCredit {
    mapping(string => good) public pointsMarket;
    string[] public goodsIndex;
    address public manager;
    
    constructor() public {
        manager = msg.sender;
    }
    
    function get_goodsInfo() public view returns(good[] memory) {
        uint len = goodsIndex.length;
        
        good[] memory goods = new good[](len);
        
        for(uint i=0;i<len;i++) {
            goods[i] = pointsMarket[goodsIndex[i]];
        }
        
        return goods;
    }
    
    function set_newGood(string memory _id,string memory _name,uint _prize,uint _count) external {
        require(!pointsMarket[_id].effectivity,"this good exist!");
        
        good storage temp = pointsMarket[_id];
        
        temp.id = _id;
        temp.name = _name;
        temp.price = _prize;
        temp.count = _count;
        temp.effectivity = true;
        
        goodsIndex.push(_id);
    }
    
    function update_good(string memory _id,uint _count) external {
        require(pointsMarket[_id].effectivity,"this good not exist!");
        
        pointsMarket[_id].count += _count;
    }
    
    function delete_good(string memory _id,uint _count) public {
        require(pointsMarket[_id].effectivity,"this good not exist!");
        
        good storage item = pointsMarket[_id];
        
        if(item.count > _count) {
            item.count -= _count;
        }else{
            uint len = goodsIndex.length;
            for(uint i=0;i<len;i++) {
                if(keccak256(bytes(goodsIndex[i])) == keccak256(bytes(_id))) {
                    goodsIndex[i] = goodsIndex[len - 1];
                }
            }
            
            goodsIndex.pop();
            delete pointsMarket[_id];
        }
    }
}
