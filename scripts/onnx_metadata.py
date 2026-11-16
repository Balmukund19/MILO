"""Read ONNX ModelProto metadata without loading tensor data or installing ONNX."""
import io

def varint(stream):
    result = shift = 0
    while True:
        raw = stream.read(1)
        if not raw:
            raise EOFError
        byte = raw[0]
        result |= (byte & 127) << shift
        if not byte & 128:
            return result
        shift += 7
        if shift > 63:
            raise ValueError('Invalid protobuf integer')

def fields(stream):
    while True:
        try:
            tag = varint(stream)
        except EOFError:
            return
        number, wire = tag >> 3, tag & 7
        if wire == 2:
            size = varint(stream)
            if number in (1, 2, 14) and size < 1048576:
                yield number, stream.read(size)
            else:
                stream.seek(size, 1)
        elif wire == 0:
            varint(stream)
        elif wire in (1, 5):
            stream.seek(8 if wire == 1 else 4, 1)
        else:
            raise ValueError('Unsupported protobuf wire type')

def metadata(path):
    result = {}
    with open(path, 'rb') as stream:
        for number, value in fields(stream):
            if number == 14:
                entry = dict(fields(io.BytesIO(value)))
                if 1 in entry and 2 in entry:
                    result[entry[1].decode()] = entry[2].decode()
    return result

if __name__ == '__main__':
    import sys, json
    print(json.dumps(metadata(sys.argv[1]), indent=2))
