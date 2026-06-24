function createTailFloatReg(precision: number) {
  return new RegExp(`(.{${precision}})$`);
}

type NumString = `${number}`;
const extractReg = /^([+-]?)(\d+)$/;
function extractSign(numString: NumString) {
  const result = numString.match(extractReg);
  return {
    sign: result?.[1] ?? '',
    num: result?.[2] ?? ''
  };
}

const tailFolatReg = [1, 2, 3, 4].map((num) => createTailFloatReg(num));

function toBigInt(numString: NumString, precision = 4) {
  numString = numString ?? '0';
  numString = `${numString}`;
  const [intNum, floatNum] = numString.split('.');
  let result = '';
  if (floatNum) {
    let precisionFloatNum = floatNum.slice(0, precision);
    result = `${intNum}${precisionFloatNum.padEnd(precision, '0')}`;
  } else {
    result = `${intNum}${'0'.repeat(precision)}`;
  }
  return BigInt(result);
}

function toString(bigInt: BigInt, precision = 4) {
  const num = bigInt.toString().replace('n', '');
  if (precision == 0) {
    return num;
  }
  let { sign, num: realNum } = extractSign(num as NumString);
  realNum = realNum.padStart(precision + 1, '0');
  const reg = tailFolatReg[precision - 1] ?? createTailFloatReg(precision);
  return sign + realNum.replace(reg, '.$1');
}

function add(numStr1: NumString, numStr2: NumString, precision = 4) {
  try {
    const result = toBigInt(numStr1, precision) + toBigInt(numStr2, precision);
    return toString(result);
  } catch (e) {
    return undefined;
  }
}

function subtraction(numStr1: NumString, numStr2: NumString, precision = 4) {
  try {
    const result = toBigInt(numStr1, precision) - toBigInt(numStr2, precision);
    return toString(result);
  } catch (e) {
    return undefined;
  }
}

export { add, subtraction };

/*
console.assert(add('10', '10', 0) == '20', `add('10', '10', 0)`);
console.assert(add('10.12', '10') == '20.1200', `add('10.12', '10')`);
console.assert(
  add('10.1234', '100.2345') == '110.3579',
  `add('10.1234', '100.2345')`
);
console.assert(
  add('10.54', '100.55', 2) == '111.09',
  `add('10.54', '100.55', 2)`
);
console.assert(
  add('10.551', '100.55', 3) == '111.101',
  `add('10.551', '100.55', 3)`
);
console.assert(
  add('10.551', '100.5574', 7) == '111.1084000',
  `add('10.551', '100.5574')`
);
console.assert(add('10.551', 'a', 7) == undefined, `add('10.551', 'a', 7)`);
console.assert(add('', '') == '0.0000', `add('', '')`);
console.assert(add('', '', 2) == '0.00', `add('', '', 2)`);
console.assert(add('') == undefined, `add('10.551', 'a', 7)`);
console.assert(add('-1.1', '-1.001') == '-2.1010', `add('-1.1', '-1.001')`);
console.assert(add('-1.1', '1.001') == '-0.0990', `add('-1.1', '1.001')`);
console.assert(add('0.1', '0.001') == '0.1010', `add('0.1', '0.001')`);
console.assert(add('-0.1', '+0.001') == '-0.0990', `add('-0.1', '+0.001')`);
console.assert(add('0.1', '+0.001') == '0.1010', `add('0.1', '+0.001')`);
console.assert(add('+0.1', '+0.001') == '0.1010', `add('+0.1', '+0.001')`);
*/
